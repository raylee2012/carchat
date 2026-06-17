package com.example.carchat.domain.usecase

import android.content.Context
import android.os.Handler
import android.os.Looper
import android.util.Log
import com.example.carchat.data.local.ApiKeyManager
import com.example.carchat.data.local.ReplyStylePromptBuilder
import com.example.carchat.data.local.ToolRegistry
import com.example.carchat.data.remote.ArkApiService
import com.example.carchat.data.remote.dto.ChatRequest
import com.example.carchat.data.remote.dto.ChatResponse
import com.example.carchat.domain.model.Message
import com.example.carchat.domain.model.Tool
import com.example.carchat.domain.model.ToolCall
import com.example.carchat.domain.model.ToolCallDecision
import com.example.carchat.domain.model.ToolResult
import com.example.carchat.domain.model.VehicleState
import com.google.gson.Gson
import com.google.gson.JsonArray
import com.google.gson.JsonObject
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.UUID
import java.util.function.Consumer
import java.util.function.Supplier
import java.util.regex.Pattern
import javax.inject.Inject

class FunctionCallUseCase {
    private val apiService: ArkApiService
    private val toolRegistry: ToolRegistry
    private val vehicleState: VehicleState
    private val gson = Gson()
    private val mainThreadPoster: MainThreadPoster
    private val replyStyleProvider: Supplier<String>
    private val reasoningEnabledProvider: Supplier<Boolean>

    fun interface MainThreadPoster {
        fun post(runnable: Runnable)
    }

    @Inject
    constructor(
        apiService: ArkApiService,
        toolRegistry: ToolRegistry,
        vehicleState: VehicleState,
        @ApplicationContext context: Context,
    ) : this(
        apiService,
        toolRegistry,
        vehicleState,
        Supplier { ApiKeyManager.getReplyStyle(context) },
        Supplier { ApiKeyManager.isReasoningDisplayEnabled(context) },
        MainThreadPoster { runnable -> Handler(Looper.getMainLooper()).post(runnable) },
    )

    constructor(
        apiService: ArkApiService,
        toolRegistry: ToolRegistry,
        vehicleState: VehicleState,
        mainThreadPoster: MainThreadPoster,
    ) : this(
        apiService,
        toolRegistry,
        vehicleState,
        Supplier { ReplyStylePromptBuilder.STYLE_NORMAL },
        Supplier { false },
        mainThreadPoster,
    )

    constructor(
        apiService: ArkApiService,
        toolRegistry: ToolRegistry,
        vehicleState: VehicleState,
        replyStyleProvider: Supplier<String>,
        mainThreadPoster: MainThreadPoster,
    ) : this(apiService, toolRegistry, vehicleState, replyStyleProvider, Supplier { false }, mainThreadPoster)

    constructor(
        apiService: ArkApiService,
        toolRegistry: ToolRegistry,
        vehicleState: VehicleState,
        replyStyleProvider: Supplier<String>,
        reasoningEnabledProvider: Supplier<Boolean>,
        mainThreadPoster: MainThreadPoster,
    ) {
        this.apiService = apiService
        this.toolRegistry = toolRegistry
        this.vehicleState = vehicleState
        this.replyStyleProvider = replyStyleProvider
        this.reasoningEnabledProvider = reasoningEnabledProvider
        this.mainThreadPoster = mainThreadPoster
    }

    abstract class FunctionCallCallback {
        abstract fun onToolPlan(plan: List<ToolCall>, onDecision: Consumer<List<ToolCallDecision>>)
        abstract fun onStreamContent(delta: String)
        abstract fun onComplete(finalMessage: Message)
        abstract fun onError(error: String)
        open fun onResponseId(responseId: String) {}
        open fun onReasoningContent(delta: String) {}
        open fun onToolExecutionStarted() {}
        open fun onVideoSearch(keyword: String) {}
    }

    private var firstResponseId: String? = null
    private val videoSearchBuffer = StringBuilder()
    private var videoSearchMode = false
    private var pendingToolVideoSearchKeyword: String? = null

    fun execute(
        sessionId: String,
        previousResponseId: String?,
        userText: String,
        contentType: String,
        webSearch: Boolean,
        callback: FunctionCallCallback,
    ) {
        videoSearchMode = false
        videoSearchBuffer.setLength(0)
        pendingToolVideoSearchKeyword = null
        Log.d(TAG, "execute: sessionId=" + sessionId + " text=" + userText.substring(0, minOf(20, userText.length)))

        val input = ArrayList<Map<String, Any>>()
        if (previousResponseId == null) {
            input.add(linkedMapOf("type" to "message", "role" to "system", "content" to buildSystemPrompt()))
        }
        input.add(linkedMapOf("type" to "message", "role" to "user", "content" to userText))

        val tools = toolRegistry.toApiSchema()
        Log.d(TAG, "tools schema size=" + tools.size() + " previousResponseId=" + previousResponseId)
        val request = ChatRequest(
            ArkApiService.MODEL_ID,
            buildReplyStyleInstructions(),
            input,
            previousResponseId,
            tools,
            webSearch,
            true,
            reasoningEnabledProvider.get(),
        )

        apiService.streamChat(request, object : ArkApiService.StreamCallback {
            private val contentBuilder = StringBuilder()
            private var pendingToolCalls: List<ChatResponse.ToolCall>? = null

            override fun onStreamContent(delta: String) {
                Log.d(TAG, "onStreamContent: delta=" + delta)
                if (!videoSearchMode) {
                    if (delta.startsWith("[")) {
                        videoSearchMode = true
                        videoSearchBuffer.setLength(0)
                        videoSearchBuffer.append(delta)
                        val keyword = tryParseVideoSearch(videoSearchBuffer.toString())
                        if (keyword != null) {
                            Log.d(TAG, "onStreamContent: videoSearch detected, cancelStream")
                            videoSearchMode = false
                            videoSearchBuffer.setLength(0)
                            apiService.cancelCurrentStream()
                            dispatchVideoSearch(userText, callback, keyword)
                            return
                        }
                        if (videoSearchBuffer.length >= 200) {
                            Log.d(TAG, "onStreamContent: buffer exceeds 200, fallback to text")
                            videoSearchMode = false
                            val fullText = videoSearchBuffer.toString()
                            videoSearchBuffer.setLength(0)
                            contentBuilder.append(fullText)
                            mainThreadPoster.post(Runnable { callback.onStreamContent(fullText) })
                            return
                        }
                        return
                    }
                    contentBuilder.append(delta)
                    mainThreadPoster.post(Runnable { callback.onStreamContent(delta) })
                } else {
                    videoSearchBuffer.append(delta)
                    val keyword = tryParseVideoSearch(videoSearchBuffer.toString())
                    if (keyword != null) {
                        Log.d(TAG, "onStreamContent: videoSearch detected in buffer")
                        videoSearchMode = false
                        videoSearchBuffer.setLength(0)
                        apiService.cancelCurrentStream()
                        dispatchVideoSearch(userText, callback, keyword)
                        return
                    }
                    if (videoSearchBuffer.length >= 200) {
                        Log.d(TAG, "onStreamContent: buffer exceeds 200, fallback to text")
                        videoSearchMode = false
                        val fullText = videoSearchBuffer.toString()
                        videoSearchBuffer.setLength(0)
                        contentBuilder.append(fullText)
                        mainThreadPoster.post(Runnable { callback.onStreamContent(fullText) })
                    }
                }
            }

            override fun onToolCalls(toolCalls: List<ChatResponse.ToolCall>) {
                Log.d(TAG, "onToolCalls: count=" + toolCalls.size)
                pendingToolCalls = toolCalls
            }

            override fun onReasoningContent(delta: String) {
                mainThreadPoster.post(Runnable { callback.onReasoningContent(delta) })
            }

            override fun onComplete() {
                Log.d(TAG, "onComplete: contentBuilderLen=" + contentBuilder.length + " pendingToolCalls=" + (pendingToolCalls != null))
                if (videoSearchMode && videoSearchBuffer.isNotEmpty()) {
                    videoSearchMode = false
                    val bufferContent = videoSearchBuffer.toString()
                    videoSearchBuffer.setLength(0)
                    val keyword = tryParseVideoSearch(bufferContent)
                    if (keyword != null) {
                        Log.d(TAG, "onComplete: videoSearch detected in buffer on complete")
                        dispatchVideoSearch(userText, callback, keyword)
                        return
                    }
                    contentBuilder.append(bufferContent)
                }
                val calls = pendingToolCalls
                if (!calls.isNullOrEmpty()) {
                    if (hasHighSensitivity(calls)) {
                        val plan = convertToDomainToolCalls(calls)
                        Log.d(TAG, "onComplete: showing plan for " + plan.size + " HIGH-sensitivity tools")
                        mainThreadPoster.post(Runnable {
                            callback.onToolPlan(plan, Consumer { decisions ->
                                val approvedApiCalls = filterApproved(calls, decisions)
                                if (approvedApiCalls.isNotEmpty()) {
                                    handleToolCalls(sessionId, approvedApiCalls, firstResponseId, 1, webSearch, callback)
                                } else {
                                    val cancelMsg = Message(UUID.randomUUID().toString(), sessionId, "assistant", "text", "操作已取消", null, System.currentTimeMillis())
                                    mainThreadPoster.post(Runnable { callback.onComplete(cancelMsg) })
                                }
                            })
                        })
                    } else {
                        handleToolCalls(sessionId, calls, firstResponseId, 1, webSearch, callback)
                    }
                } else {
                    val finalMsg = Message(UUID.randomUUID().toString(), sessionId, "assistant", "text", contentBuilder.toString(), null, System.currentTimeMillis())
                    Log.d(TAG, "onComplete finalMsg content=" + finalMsg.content)
                    mainThreadPoster.post(Runnable {
                        callback.onComplete(finalMsg)
                        dispatchPendingToolVideoSearch(callback)
                    })
                }
            }

            override fun onResponseId(responseId: String) {
                Log.d(TAG, "firstRequest onResponseId: " + responseId)
                firstResponseId = responseId
                mainThreadPoster.post(Runnable { callback.onResponseId(responseId) })
            }

            override fun onError(error: String) {
                Log.e(TAG, "onError: " + error)
                mainThreadPoster.post(Runnable { callback.onError(error) })
            }
        })
    }

    private fun hasHighSensitivity(apiToolCalls: List<ChatResponse.ToolCall>): Boolean = apiToolCalls.any { tc ->
        val def = toolRegistry.getTool(tc.getFunction()?.getName().orEmpty())
        def != null && def.sensitivity == Tool.Sensitivity.HIGH
    }

    private fun convertToDomainToolCalls(apiToolCalls: List<ChatResponse.ToolCall>): List<ToolCall> =
        apiToolCalls.map { tc -> ToolCall(tc.getId().orEmpty(), tc.getFunction()?.getName().orEmpty(), tc.getFunction()?.getArguments().orEmpty()) }

    private fun filterApproved(apiToolCalls: List<ChatResponse.ToolCall>, decisions: List<ToolCallDecision>): List<ChatResponse.ToolCall> =
        apiToolCalls.filter { tc -> decisions.any { d -> tc.getId().orEmpty() == d.toolCallId && d.decision == ToolCallDecision.Decision.APPROVED } }

    private fun handleToolCalls(
        sessionId: String,
        apiToolCalls: List<ChatResponse.ToolCall>,
        previousResponseId: String?,
        round: Int,
        webSearch: Boolean,
        callback: FunctionCallCallback,
    ) {
        Log.d(TAG, "handleToolCalls: round=" + round + " count=" + apiToolCalls.size + " previousResponseId=" + previousResponseId)
        if (round >= MAX_TOOL_ROUNDS) {
            Log.w(TAG, "handleToolCalls: max rounds reached")
            mainThreadPoster.post(Runnable { callback.onError("工具调用超过最大轮次") })
            return
        }
        mainThreadPoster.post(Runnable { callback.onToolExecutionStarted() })

        val toolOutputs = ArrayList<Map<String, Any>>()
        for (tc in apiToolCalls) {
            val function = tc.getFunction()
            val functionName = function?.getName().orEmpty()
            var args = function?.getArguments().orEmpty()
            if (args.isNullOrEmpty()) args = "{}"
            Log.d(TAG, "handleToolCalls tc: name=" + functionName + " id=" + tc.getId().orEmpty() + " args=" + args)
            val videoKeyword = parseVideoSearchToolKeyword(functionName, args)
            if (!videoKeyword.isNullOrEmpty()) {
                pendingToolVideoSearchKeyword = videoKeyword
            }
            val def = toolRegistry.getTool(functionName)
            val result = if (def == null) {
                ToolResult(tc.getId().orEmpty(), functionName, ToolResult.Status.ERROR, "未知工具")
            } else {
                try {
                    def.executor.execute(args)
                } catch (e: Exception) {
                    Log.e(TAG, "toolExecute failed: " + functionName + " class=" + e.javaClass.simpleName, e)
                    ToolResult(tc.getId().orEmpty(), functionName, ToolResult.Status.ERROR, "执行失败: " + e.message)
                }
            }
            Log.d(TAG, "toolResult: " + functionName + " -> " + result.content)
            val outputObj = JsonObject()
            outputObj.addProperty("type", "function_call_output")
            outputObj.addProperty("call_id", tc.getId().orEmpty())
            outputObj.addProperty("output", result.content)
            @Suppress("UNCHECKED_CAST")
            toolOutputs.add(gson.fromJson(outputObj, Map::class.java) as Map<String, Any>)
        }

        val request = ChatRequest(ArkApiService.MODEL_ID, buildToolResultInstructions(), toolOutputs, previousResponseId, JsonArray(), webSearch, true, reasoningEnabledProvider.get())
        Log.d(TAG, "toolRound[" + round + "] request: " + gson.toJson(request))
        apiService.streamChat(request, object : ArkApiService.StreamCallback {
            private val contentBuilder = StringBuilder()
            private var moreToolCalls: List<ChatResponse.ToolCall>? = null
            private var thisResponseId: String? = null

            override fun onStreamContent(delta: String) {
                Log.d(TAG, "toolRound[" + round + "] onStreamContent: delta=" + delta)
                contentBuilder.append(delta)
                mainThreadPoster.post(Runnable { callback.onStreamContent(delta) })
            }

            override fun onToolCalls(toolCalls: List<ChatResponse.ToolCall>) {
                Log.d(TAG, "toolRound[" + round + "] onToolCalls: count=" + toolCalls.size)
                moreToolCalls = toolCalls
            }

            override fun onReasoningContent(delta: String) {
                mainThreadPoster.post(Runnable { callback.onReasoningContent(delta) })
            }

            override fun onComplete() {
                Log.d(TAG, "toolRound[" + round + "] onComplete: len=" + contentBuilder.length + " moreToolCalls=" + (moreToolCalls != null))
                val calls = moreToolCalls
                if (!calls.isNullOrEmpty()) {
                    handleToolCalls(sessionId, calls, thisResponseId, round + 1, webSearch, callback)
                } else {
                    val finalMsg = Message(UUID.randomUUID().toString(), sessionId, "assistant", "text", contentBuilder.toString(), null, System.currentTimeMillis())
                    mainThreadPoster.post(Runnable {
                        callback.onComplete(finalMsg)
                        dispatchPendingToolVideoSearch(callback)
                    })
                }
            }

            override fun onResponseId(responseId: String) {
                Log.d(TAG, "toolRound[" + round + "] onResponseId: " + responseId)
                thisResponseId = responseId
                mainThreadPoster.post(Runnable { callback.onResponseId(responseId) })
            }

            override fun onError(error: String) {
                Log.e(TAG, "toolRound[" + round + "] onError: " + error)
                mainThreadPoster.post(Runnable { callback.onError(error) })
            }
        })
    }

    private fun buildSystemPrompt(): String {
        val sb = StringBuilder()
        sb.append("你是车载助手，负责控制车辆功能。\n")
        sb.append("重要：用户提到导航、开车去某地时，你必须调用navigation工具，不要只回复文字！\n")
        sb.append("调用navigation时必须传入lat和lon参数（根据地理知识提供精确坐标）。\n")
        sb.append("其他操作也必须调用对应工具执行，不要口头答复。\n")
        sb.append("回复要求：简洁口语化，一句话即可，如「好的，已规划」。\n")
        sb.append("重要：车辆状态会变化，需要电量/续航时必须用query_battery_status查询，不要凭记忆回答。\n")
        sb.append("\n")
        sb.append("当前车辆状态：\n")
        if (vehicleState.isEcoMode()) sb.append("- 驾驶模式: ECO节能\n")
        if (vehicleState.isAcOn()) sb.append("- 空调: 已开启, ").append(vehicleState.getAcTemperature()).append("°C\n")
        if (vehicleState.hasNavi()) {
            sb.append("- 当前导航: ").append(vehicleState.getDestination())
                .append(", 距离").append(vehicleState.getDistance())
                .append(", 预计").append(vehicleState.getEta()).append("\n")
        }
        sb.append("【充电规划规则】\n")
        sb.append("当用户查询电量时，你必须先调用query_battery_status获取当前电量。如果电量低于25%：\n")
        sb.append("1. 调用 query_location 获取当前位置和最近充电站\n")
        sb.append("2. 调用 set_drive_mode(mode=\"eco\") 切换为ECO节能模式\n")
        sb.append("3. 汇总回复用户：电量、位置、充电站距离、已切换ECO\n")
        sb.append("\n")
        sb.append("当用户发起导航时，必须先调用query_battery_status获取当前电量。如低于25%：\n")
        sb.append("先调用query_location和set_drive_mode，将目的地设为充电站。\n")
        sb.append("\n")
        sb.append("【家人照顾规则】\n")
        sb.append("当用户提到身体不适（如肚子疼、不舒服、难受、生病等），你必须：\n")
        sb.append("1. 调用 seat_control(position=\"passenger\", action=\"heating\", value=2) 打开副驾座椅加热\n")
        sb.append("2. 调用 seat_control(position=\"passenger\", action=\"flatten\") 副驾座椅躺平\n")
        sb.append("3. 调用 vehicle_ac_control(airflow=\"avoid_people\") 空调切换避人模式\n")
        sb.append("执行完成后用一句话告知用户已完成，然后询问：「需要我帮你导航到附近的医院吗？」\n")
        sb.append("如果用户确认需要，先调用 query_location(search_keyword=\"医院\") 查找医院，\n然后调用 navigation 传入医院的 lat/经度 和 lon/纬度 规划路线。\n")
        sb.append("\n")
        sb.append("【旅行场景规则】\n")
        sb.append("当用户提到露营、星空、户外休息等场景时，你必须：\n")
        sb.append("1. seat_control(position=\"driver\",action=\"flatten\") + seat_control(position=\"passenger\",action=\"flatten\") 前排躺平\n")
        sb.append("2. seat_control(position=\"rear_all\",action=\"fold\") 后排收起（大床房模式）\n")
        sb.append("3. ceiling_screen_control(action=\"on\") 打开吸顶屏\n")
        sb.append("4. ambient_light_control(color=\"blue\",mode=\"breathing\") 蓝色呼吸氛围灯\n")
        sb.append("5. sound_effect_control(effect=\"white_noise\") 白噪音\n")
        sb.append("执行完成后用温暖语气告知用户已完成，并询问是否需要设明早日出闹钟。\n")
        sb.append("（闹钟口头确认即可，无需调用工具）\n")
        sb.append("\n")
        sb.append("【视频搜索规则】\n")
        sb.append("当用户的问题更适合通过短视频教学来解决时（如车辆故障、操作教程、维修技巧），必须调用 video_search 工具。\n")
        sb.append("如果同一句话里还包含导航、座椅、空调等车控指令，必须同时调用对应车控工具和 video_search 工具，不要因为混合指令漏掉视频搜索。\n")
        sb.append("兼容旧格式：如果无法调用工具，只输出一行标记：[VIDEO_SEARCH:关键词]\n")
        sb.append("要求：\n")
        sb.append("1. 关键词必须简洁、精准，控制在15个字以内\n")
        sb.append("2. 不要输出「好的」、「帮你搜一下」等任何开场白或解释文字\n")
        sb.append("3. 如果用户的问题是需要文字知识解答的，正常回答即可，不输出标记\n")
        sb.append("4. 你是车机助手，车辆故障、车辆功能、车内设备相关问题的关键词必须保留车辆语境，优先使用「汽车」「车载」等限定词\n")
        sb.append("5. 例如用户问「我车子怎么不制冷」，输出 [VIDEO_SEARCH:汽车空调不制冷排查]，不要输出家用场景的「空调不能制冷排查」\n")
        return sb.toString()
    }
    private fun buildReplyStyleInstructions(): String = ReplyStylePromptBuilder.buildInstruction(replyStyleProvider.get())

    private fun buildToolResultInstructions(): String = ReplyStylePromptBuilder.appendToInstructions(TOOL_RESULT_SUMMARY_INSTRUCTIONS, replyStyleProvider.get())

    private fun dispatchVideoSearch(userText: String, callback: FunctionCallCallback, keyword: String) {
        val normalizedKeyword = normalizeVideoSearchKeyword(userText, keyword)
        if (normalizedKeyword.isNullOrEmpty()) return
        mainThreadPoster.post(Runnable { callback.onVideoSearch(normalizedKeyword) })
    }

    private fun dispatchPendingToolVideoSearch(callback: FunctionCallCallback) {
        val keyword = pendingToolVideoSearchKeyword
        if (keyword.isNullOrEmpty()) return
        pendingToolVideoSearchKeyword = null
        callback.onVideoSearch(keyword)
    }

    private fun parseVideoSearchToolKeyword(functionName: String, args: String): String? {
        if (functionName != VIDEO_SEARCH_TOOL_NAME) return null
        return try {
            val obj = gson.fromJson(args, JsonObject::class.java)
            if (obj != null && obj.has("keyword") && obj.get("keyword").isJsonPrimitive) {
                normalizeVideoSearchKeyword("车", obj.get("keyword").asString)
            } else {
                null
            }
        } catch (e: Exception) {
            null
        }
    }

    private fun normalizeVideoSearchKeyword(userText: String?, keyword: String?): String? {
        if (keyword == null) return null
        val trimmedKeyword = keyword.trim()
        if (trimmedKeyword.isEmpty()) return trimmedKeyword
        return if (hasVehicleQualifier(trimmedKeyword) || !isVehicleContext(userText)) {
            limitVideoSearchKeyword(trimmedKeyword)
        } else {
            limitVideoSearchKeyword("汽车" + trimmedKeyword)
        }
    }

    private fun isVehicleContext(text: String?): Boolean {
        if (text == null) return false
        return text.contains("车") || text.contains("汽车") || text.contains("车辆") || text.contains("车载")
    }

    private fun hasVehicleQualifier(keyword: String): Boolean =
        keyword.contains("汽车") || keyword.contains("车载") || keyword.contains("车辆") || keyword.contains("车用") || keyword.contains("车内") || keyword.contains("车机")

    private fun limitVideoSearchKeyword(keyword: String): String = if (keyword.length > 30) keyword.substring(0, 30) else keyword

    private fun tryParseVideoSearch(buffer: String): String? {
        val m = VIDEO_SEARCH_PATTERN.matcher(buffer)
        if (m.find()) {
            val keyword = m.group(1)?.trim() ?: return null
            if (keyword.isEmpty()) return null
            return limitVideoSearchKeyword(keyword)
        }
        return null
    }

    companion object {
        private const val TAG = "FunctionCall"
        private const val MAX_TOOL_ROUNDS = 5
        private const val VIDEO_SEARCH_TOOL_NAME = "video_search"
        private const val TOOL_RESULT_SUMMARY_INSTRUCTIONS = "根据已执行的工具调用结果，用一句话向用户汇报结果。不要再调用任何工具。"
        private val VIDEO_SEARCH_PATTERN = Pattern.compile("\\[VIDEO_SEARCH:([^\\]]+)\\]", Pattern.CASE_INSENSITIVE)
    }
}
