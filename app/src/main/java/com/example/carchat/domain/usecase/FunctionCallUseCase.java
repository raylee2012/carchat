package com.example.carchat.domain.usecase;

import android.content.Context;
import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import com.example.carchat.data.local.ApiKeyManager;
import com.example.carchat.data.local.ReplyStylePromptBuilder;
import com.example.carchat.data.local.ToolRegistry;
import com.example.carchat.data.remote.ArkApiService;
import com.example.carchat.data.remote.dto.ChatRequest;
import com.example.carchat.data.remote.dto.ChatResponse;
import com.example.carchat.domain.model.Message;
import com.example.carchat.domain.model.ToolCall;
import com.example.carchat.domain.model.ToolCallDecision;
import com.example.carchat.domain.model.ToolResult;
import com.example.carchat.domain.model.VehicleState;
import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;
import java.util.function.Supplier;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import javax.inject.Inject;

import dagger.hilt.android.qualifiers.ApplicationContext;

public class FunctionCallUseCase {

    private static final String TAG = "FunctionCall";
    private static final int MAX_TOOL_ROUNDS = 5;
    private static final String TOOL_RESULT_SUMMARY_INSTRUCTIONS =
        "根据已执行的工具调用结果，用一句话向用户汇报结果。不要再调用任何工具。";
    private final ArkApiService apiService;
    private final ToolRegistry toolRegistry;
    private final VehicleState vehicleState;
    private final Gson gson = new Gson();
    private final MainThreadPoster mainThreadPoster;
    private final Supplier<String> replyStyleProvider;
    private final Supplier<Boolean> reasoningEnabledProvider;

    interface MainThreadPoster {
        void post(Runnable runnable);
    }

    @Inject
    public FunctionCallUseCase(ArkApiService apiService, ToolRegistry toolRegistry, VehicleState vehicleState,
                               @ApplicationContext Context context) {
        this(
            apiService,
            toolRegistry,
            vehicleState,
            () -> ApiKeyManager.getReplyStyle(context),
            () -> ApiKeyManager.isReasoningDisplayEnabled(context),
            new Handler(Looper.getMainLooper())::post
        );
    }

    FunctionCallUseCase(ArkApiService apiService, ToolRegistry toolRegistry, VehicleState vehicleState,
                        MainThreadPoster mainThreadPoster) {
        this(apiService, toolRegistry, vehicleState, () -> ReplyStylePromptBuilder.STYLE_NORMAL, mainThreadPoster);
    }

    FunctionCallUseCase(ArkApiService apiService, ToolRegistry toolRegistry, VehicleState vehicleState,
                        Supplier<String> replyStyleProvider, MainThreadPoster mainThreadPoster) {
        this(apiService, toolRegistry, vehicleState, replyStyleProvider, () -> false, mainThreadPoster);
    }

    FunctionCallUseCase(ArkApiService apiService, ToolRegistry toolRegistry, VehicleState vehicleState,
                        Supplier<String> replyStyleProvider,
                        Supplier<Boolean> reasoningEnabledProvider,
                        MainThreadPoster mainThreadPoster) {
        this.apiService = apiService;
        this.toolRegistry = toolRegistry;
        this.vehicleState = vehicleState;
        this.replyStyleProvider = replyStyleProvider;
        this.reasoningEnabledProvider = reasoningEnabledProvider;
        this.mainThreadPoster = mainThreadPoster;
    }

    public interface FunctionCallCallback {
        void onToolPlan(List<ToolCall> plan, Consumer<List<ToolCallDecision>> onDecision);
        void onStreamContent(String delta);
        void onComplete(Message finalMessage);
        void onError(String error);
        default void onResponseId(String responseId) {}
        default void onReasoningContent(String delta) {}
        default void onToolExecutionStarted() {}
        /* 视频搜索标记被 LLM 触发时回调 */
        default void onVideoSearch(String keyword) {}
    }

    private String firstResponseId;
    /* 视频搜索标记缓冲：累积 SSE delta 直到匹配完整 [VIDEO_SEARCH:关键词] */
    private final StringBuilder videoSearchBuffer = new StringBuilder();
    /* 是否进入标记缓冲模式（首个 delta 以 '[' 开头） */
    private boolean videoSearchMode = false;

    public void execute(String sessionId, String previousResponseId,
                        String userText, String contentType,
                        boolean webSearch, FunctionCallCallback callback) {
        videoSearchMode = false;
        videoSearchBuffer.setLength(0);
        Log.d(TAG, "execute: sessionId=" + sessionId + " text=" + userText.substring(0, Math.min(20, userText.length())));
        List<Map<String, Object>> input = new ArrayList<>();
        String systemPrompt = buildSystemPrompt();

        if (previousResponseId == null) {
            Map<String, Object> sysMsg = new java.util.LinkedHashMap<>();
            sysMsg.put("type", "message");
            sysMsg.put("role", "system");
            sysMsg.put("content", systemPrompt);
            input.add(sysMsg);
        }

        Map<String, Object> userMsg = new java.util.LinkedHashMap<>();
        userMsg.put("type", "message");
        userMsg.put("role", "user");
        userMsg.put("content", userText);
        input.add(userMsg);

        JsonArray tools = toolRegistry.toApiSchema();
        Log.d(TAG, "tools schema size=" + tools.size() + " previousResponseId=" + previousResponseId);

        boolean enableReasoning = reasoningEnabledProvider.get();
        ChatRequest request = new ChatRequest(
            ArkApiService.MODEL_ID,
            buildReplyStyleInstructions(),
            input,
            previousResponseId,
            tools,
            webSearch,
            true,
            enableReasoning
        );

        apiService.streamChat(request, new ArkApiService.StreamCallback() {
            private final StringBuilder contentBuilder = new StringBuilder();
            private List<ChatResponse.ToolCall> pendingToolCalls = null;

            @Override
            public void onStreamContent(String delta) {
                Log.d(TAG, "onStreamContent: delta=" + delta);
                if (!videoSearchMode) {
                    /* 未进入缓冲模式，检查首个字符是否为 '[' */
                    if (delta.startsWith("[")) {
                        /* 进入标记缓冲模式，不转发 delta 给 ViewModel */
                        videoSearchMode = true;
                        videoSearchBuffer.setLength(0);
                        videoSearchBuffer.append(delta);
                        String keyword = tryParseVideoSearch(videoSearchBuffer.toString());
                        if (keyword != null) {
                            /* 标记完整，取消流并触发视频搜索回调 */
                            Log.d(TAG, "onStreamContent: videoSearch detected, cancelStream");
                            videoSearchMode = false;  // 重置标记状态，防止 onComplete 重复触发
                            videoSearchBuffer.setLength(0);
                            apiService.cancelCurrentStream();
                            dispatchVideoSearch(userText, callback, keyword);
                            return;
                        }
                        if (videoSearchBuffer.length() >= 200) {
                            /* 缓冲超限未匹配到标记，回退为普通文本 */
                            Log.d(TAG, "onStreamContent: buffer exceeds 200, fallback to text");
                            videoSearchMode = false;
                            String fullText = videoSearchBuffer.toString();
                            videoSearchBuffer.setLength(0);
                            contentBuilder.append(fullText);
                            mainThreadPoster.post(() -> callback.onStreamContent(fullText));
                            return;
                        }
                        /* 未匹配、未超限，继续等待更多 delta */
                        return;
                    }
                    /* 首位不是 '['，正常流式渲染 */
                    contentBuilder.append(delta);
                    mainThreadPoster.post(() -> callback.onStreamContent(delta));
                } else {
                    /* 已在缓冲模式，追加 delta 并尝试匹配 */
                    videoSearchBuffer.append(delta);
                    String keyword = tryParseVideoSearch(videoSearchBuffer.toString());
                    if (keyword != null) {
                        /* 标记完整，取消流并触发视频搜索回调 */
                        Log.d(TAG, "onStreamContent: videoSearch detected in buffer");
                        videoSearchMode = false;  // 重置标记状态，防止 onComplete 重复触发
                        videoSearchBuffer.setLength(0);
                        apiService.cancelCurrentStream();
                        dispatchVideoSearch(userText, callback, keyword);
                        return;
                    }
                    if (videoSearchBuffer.length() >= 200) {
                        /* 缓冲超限，回退为普通文本 */
                        Log.d(TAG, "onStreamContent: buffer exceeds 200, fallback to text");
                        videoSearchMode = false;
                        String fullText = videoSearchBuffer.toString();
                        videoSearchBuffer.setLength(0);
                        contentBuilder.append(fullText);
                        mainThreadPoster.post(() -> callback.onStreamContent(fullText));
                        return;
                    }
                    /* 未匹配、未超限，继续等待 */
                }
            }

            @Override
            public void onToolCalls(List<ChatResponse.ToolCall> toolCalls) {
                Log.d(TAG, "onToolCalls: count=" + toolCalls.size());
                pendingToolCalls = toolCalls;
            }

            @Override
            public void onReasoningContent(String delta) {
                mainThreadPoster.post(() -> callback.onReasoningContent(delta));
            }

            @Override
            public void onComplete() {
                Log.d(TAG, "onComplete: contentBuilderLen=" + contentBuilder.length() + " pendingToolCalls=" + (pendingToolCalls != null));
                /* 流结束时缓冲中有未决内容，先尝试解析标记 */
                if (videoSearchMode && videoSearchBuffer.length() > 0) {
                    videoSearchMode = false;
                    String bufferContent = videoSearchBuffer.toString();
                    videoSearchBuffer.setLength(0);
                    String keyword = tryParseVideoSearch(bufferContent);
                    if (keyword != null) {
                        /* 缓冲中包含完整标记，触发视频搜索（不再创建 finalMsg） */
                        Log.d(TAG, "onComplete: videoSearch detected in buffer on complete");
                        dispatchVideoSearch(userText, callback, keyword);
                        return;
                    }
                    /* 不是标记，追加到 contentBuilder 作为普通文本的一部分 */
                    contentBuilder.append(bufferContent);
                }
                if (pendingToolCalls != null && !pendingToolCalls.isEmpty()) {
                    if (hasHighSensitivity(pendingToolCalls)) {
                        List<ToolCall> plan = convertToDomainToolCalls(pendingToolCalls);
                        Log.d(TAG, "onComplete: showing plan for " + plan.size() + " HIGH-sensitivity tools");
                        mainThreadPoster.post(() -> callback.onToolPlan(plan, decisions -> {
                            List<ChatResponse.ToolCall> approvedApiCalls = filterApproved(pendingToolCalls, decisions);
                            if (!approvedApiCalls.isEmpty()) {
                                handleToolCalls(sessionId, approvedApiCalls, firstResponseId, 1, webSearch, callback);
                            } else {
                                Message cancelMsg = new Message(
                                    java.util.UUID.randomUUID().toString(),
                                    sessionId, "assistant", "text",
                                    "操作已取消", null,
                                    System.currentTimeMillis()
                                );
                                mainThreadPoster.post(() -> callback.onComplete(cancelMsg));
                            }
                        }));
                    } else {
                        handleToolCalls(sessionId, pendingToolCalls, firstResponseId, 1, webSearch, callback);
                    }
                } else {
                    Message finalMsg = new Message(
                        java.util.UUID.randomUUID().toString(),
                        sessionId, "assistant", "text",
                        contentBuilder.toString(), null,
                        System.currentTimeMillis()
                    );
                    Log.d(TAG, "onComplete finalMsg content=" + finalMsg.getContent());
                    mainThreadPoster.post(() -> callback.onComplete(finalMsg));
                }
            }

            @Override
            public void onResponseId(String responseId) {
                Log.d(TAG, "firstRequest onResponseId: " + responseId);
                firstResponseId = responseId;
                mainThreadPoster.post(() -> callback.onResponseId(responseId));
            }

            @Override
            public void onError(String error) {
                Log.e(TAG, "onError: " + error);
                mainThreadPoster.post(() -> callback.onError(error));
            }
        });
    }

    private boolean hasHighSensitivity(List<ChatResponse.ToolCall> apiToolCalls) {
        for (ChatResponse.ToolCall tc : apiToolCalls) {
            ToolDefinition def = toolRegistry.getTool(tc.getFunction().getName());
            if (def != null && def.getSensitivity() == com.example.carchat.domain.model.Tool.Sensitivity.HIGH) {
                return true;
            }
        }
        return false;
    }

    private List<ToolCall> convertToDomainToolCalls(List<ChatResponse.ToolCall> apiToolCalls) {
        List<ToolCall> plan = new ArrayList<>();
        for (ChatResponse.ToolCall tc : apiToolCalls) {
            plan.add(new ToolCall(tc.getId(), tc.getFunction().getName(), tc.getFunction().getArguments()));
        }
        return plan;
    }

    private List<ChatResponse.ToolCall> filterApproved(List<ChatResponse.ToolCall> apiToolCalls,
                                                        List<ToolCallDecision> decisions) {
        List<ChatResponse.ToolCall> approved = new ArrayList<>();
        for (ChatResponse.ToolCall tc : apiToolCalls) {
            for (ToolCallDecision d : decisions) {
                if (tc.getId().equals(d.getToolCallId()) && d.getDecision() == ToolCallDecision.Decision.APPROVED) {
                    approved.add(tc);
                    break;
                }
            }
        }
        return approved;
    }

    private void handleToolCalls(String sessionId, List<ChatResponse.ToolCall> apiToolCalls,
                                 String previousResponseId, int round,
                                 boolean webSearch, FunctionCallCallback callback) {
        Log.d(TAG, "handleToolCalls: round=" + round + " count=" + apiToolCalls.size() + " previousResponseId=" + previousResponseId);
        if (round >= MAX_TOOL_ROUNDS) {
            Log.w(TAG, "handleToolCalls: max rounds reached");
            mainThreadPoster.post(() -> callback.onError("工具调用超过最大轮次"));
            return;
        }
        mainThreadPoster.post(() -> callback.onToolExecutionStarted());

        List<Map<String, Object>> toolOutputs = new ArrayList<>();

        for (ChatResponse.ToolCall tc : apiToolCalls) {
            String args = tc.getFunction().getArguments();
            if (args == null || args.isEmpty()) {
                args = "{}";
            }
            Log.d(TAG, "handleToolCalls tc: name=" + tc.getFunction().getName() + " id=" + tc.getId() + " args=" + args);

            ToolDefinition def = toolRegistry.getTool(tc.getFunction().getName());
            ToolResult result;
            if (def == null) {
                result = new ToolResult(tc.getId(), tc.getFunction().getName(),
                    ToolResult.Status.ERROR, "未知工具");
            } else {
                try {
                    result = def.getExecutor().execute(args);
                } catch (Exception e) {
                    Log.e(TAG, "toolExecute failed: " + tc.getFunction().getName()
                        + " class=" + e.getClass().getSimpleName(), e);
                    result = new ToolResult(tc.getId(), tc.getFunction().getName(),
                        ToolResult.Status.ERROR, "执行失败: " + e.getMessage());
                }
            }
            Log.d(TAG, "toolResult: " + tc.getFunction().getName() + " -> " + result.getContent());

            JsonObject outputObj = new JsonObject();
            outputObj.addProperty("type", "function_call_output");
            outputObj.addProperty("call_id", tc.getId());
            outputObj.addProperty("output", result.getContent());
            toolOutputs.add(gson.fromJson(outputObj, Map.class));
        }

        boolean enableReasoning = reasoningEnabledProvider.get();
        ChatRequest request = new ChatRequest(
            ArkApiService.MODEL_ID,
            buildToolResultInstructions(),
            toolOutputs,
            previousResponseId,
            new JsonArray(),
            webSearch,
            true,
            enableReasoning
        );
        Log.d(TAG, "toolRound[" + round + "] request: " + gson.toJson(request));

        apiService.streamChat(request, new ArkApiService.StreamCallback() {
            private final StringBuilder contentBuilder = new StringBuilder();
            private List<ChatResponse.ToolCall> moreToolCalls = null;
            private String thisResponseId;

            @Override
            public void onStreamContent(String delta) {
                Log.d(TAG, "toolRound[" + round + "] onStreamContent: delta=" + delta);
                contentBuilder.append(delta);
                mainThreadPoster.post(() -> callback.onStreamContent(delta));
            }

            @Override
            public void onToolCalls(List<ChatResponse.ToolCall> toolCalls) {
                Log.d(TAG, "toolRound[" + round + "] onToolCalls: count=" + toolCalls.size());
                moreToolCalls = toolCalls;
            }

            @Override
            public void onReasoningContent(String delta) {
                mainThreadPoster.post(() -> callback.onReasoningContent(delta));
            }

            @Override
            public void onComplete() {
                Log.d(TAG, "toolRound[" + round + "] onComplete: len=" + contentBuilder.length() + " moreToolCalls=" + (moreToolCalls != null));
                if (moreToolCalls != null && !moreToolCalls.isEmpty()) {
                    handleToolCalls(sessionId, moreToolCalls, thisResponseId, round + 1, webSearch, callback);
                } else {
                    Message finalMsg = new Message(
                        java.util.UUID.randomUUID().toString(),
                        sessionId, "assistant", "text",
                        contentBuilder.toString(), null,
                        System.currentTimeMillis()
                    );
                    mainThreadPoster.post(() -> callback.onComplete(finalMsg));
                }
            }

            @Override
            public void onResponseId(String responseId) {
                Log.d(TAG, "toolRound[" + round + "] onResponseId: " + responseId);
                thisResponseId = responseId;
                mainThreadPoster.post(() -> callback.onResponseId(responseId));
            }

            @Override
            public void onError(String error) {
                Log.e(TAG, "toolRound[" + round + "] onError: " + error);
                mainThreadPoster.post(() -> callback.onError(error));
            }
        });
    }

    private String buildSystemPrompt() {
        StringBuilder sb = new StringBuilder();
        sb.append("你是车载助手，负责控制车辆功能。\n");
        sb.append("重要：用户提到导航、开车去某地时，你必须调用navigation工具，不要只回复文字！\n");
        sb.append("调用navigation时必须传入lat和lon参数（根据地理知识提供精确坐标）。\n");
        sb.append("其他操作也必须调用对应工具执行，不要口头答复。\n");
        sb.append("回复要求：简洁口语化，一句话即可，如「好的，已规划」。\n");
        sb.append("重要：车辆状态会变化，需要电量/续航时必须用query_battery_status查询，不要凭记忆回答。\n");
        sb.append("\n");
        sb.append("当前车辆状态：\n");
        if (vehicleState.isEcoMode()) {
            sb.append("- 驾驶模式: ECO节能\n");
        }
        if (vehicleState.isAcOn()) {
            sb.append("- 空调: 已开启, ").append(vehicleState.getAcTemperature()).append("°C\n");
        }
        if (vehicleState.hasNavi()) {
            sb.append("- 当前导航: ").append(vehicleState.getDestination())
              .append(", 距离").append(vehicleState.getDistance())
              .append(", 预计").append(vehicleState.getEta()).append("\n");
        }
        sb.append("\n");
        sb.append("【充电规划规则】\n");
        sb.append("当用户查询电量时，你必须先调用query_battery_status获取当前电量。如果电量低于25%：\n");
        sb.append("1. 调用 query_location 获取当前位置和最近充电站\n");
        sb.append("2. 调用 set_drive_mode(mode=\"eco\") 切换为ECO节能模式\n");
        sb.append("3. 汇总回复用户：电量、位置、充电站距离、已切换ECO\n");
        sb.append("\n");
        sb.append("当用户发起导航时，必须先调用query_battery_status获取当前电量。如低于25%：\n");
        sb.append("先调用query_location和set_drive_mode，将目的地设为充电站。\n");
        sb.append("\n");
        sb.append("【家人照顾规则】\n");
        sb.append("当用户提到身体不适（如肚子疼、不舒服、难受、生病等），你必须：\n");
        sb.append("1. 调用 seat_control(position=\"passenger\", action=\"heating\", value=2) 打开副驾座椅加热\n");
        sb.append("2. 调用 seat_control(position=\"passenger\", action=\"flatten\") 副驾座椅躺平\n");
        sb.append("3. 调用 vehicle_ac_control(airflow=\"avoid_people\") 空调切换避人模式\n");
        sb.append("执行完成后用一句话告知用户已完成，然后询问：「需要我帮你导航到附近的医院吗？」\n");
        sb.append("如果用户确认需要，先调用 query_location(search_keyword=\"医院\") 查找医院，\n"
                + "然后调用 navigation 传入医院的 lat/经度 和 lon/纬度 规划路线。\n");
        sb.append("\n");
        sb.append("【旅行场景规则】\n");
        sb.append("当用户提到露营、星空、户外休息等场景时，你必须：\n");
        sb.append("1. seat_control(position=\"driver\",action=\"flatten\") + seat_control(position=\"passenger\",action=\"flatten\") 前排躺平\n");
        sb.append("2. seat_control(position=\"rear_all\",action=\"fold\") 后排收起（大床房模式）\n");
        sb.append("3. ceiling_screen_control(action=\"on\") 打开吸顶屏\n");
        sb.append("4. ambient_light_control(color=\"blue\",mode=\"breathing\") 蓝色呼吸氛围灯\n");
        sb.append("5. sound_effect_control(effect=\"white_noise\") 白噪音\n");
        sb.append("执行完成后用温暖语气告知用户已完成，并询问是否需要设明早日出闹钟。\n");
        sb.append("（闹钟口头确认即可，无需调用工具）\n");
        sb.append("\n");
        sb.append("【视频搜索规则】\n");
        sb.append("当用户的问题更适合通过短视频教学来解决时（如车辆故障、操作教程、维修技巧），\n");
        sb.append("不要输出任何文字回答，只输出一行标记：\n");
        sb.append("[VIDEO_SEARCH:关键词]\n");
        sb.append("要求：\n");
        sb.append("1. 关键词必须简洁、精准，控制在15个字以内\n");
        sb.append("2. 不要输出「好的」、「帮你搜一下」等任何开场白或解释文字\n");
        sb.append("3. 如果用户的问题是需要文字知识解答的，正常回答即可，不输出标记\n");
        sb.append("4. 你是车机助手，车辆故障、车辆功能、车内设备相关问题的关键词必须保留车辆语境，优先使用「汽车」「车载」等限定词\n");
        sb.append("5. 例如用户问「我车子怎么不制冷」，输出 [VIDEO_SEARCH:汽车空调不制冷排查]，不要输出家用场景的「空调不能制冷排查」\n");
        return sb.toString();
    }

    private String buildReplyStyleInstructions() {
        return ReplyStylePromptBuilder.buildInstruction(replyStyleProvider.get());
    }

    private String buildToolResultInstructions() {
        return ReplyStylePromptBuilder.appendToInstructions(
            TOOL_RESULT_SUMMARY_INSTRUCTIONS,
            replyStyleProvider.get()
        );
    }

    private void dispatchVideoSearch(String userText, FunctionCallCallback callback, String keyword) {
        String normalizedKeyword = normalizeVideoSearchKeyword(userText, keyword);
        if (normalizedKeyword == null || normalizedKeyword.isEmpty()) return;
        mainThreadPoster.post(() -> callback.onVideoSearch(normalizedKeyword));
    }

    private String normalizeVideoSearchKeyword(String userText, String keyword) {
        if (keyword == null) return null;
        String trimmedKeyword = keyword.trim();
        if (trimmedKeyword.isEmpty()) return trimmedKeyword;
        if (hasVehicleQualifier(trimmedKeyword) || !isVehicleContext(userText)) {
            return limitVideoSearchKeyword(trimmedKeyword);
        }
        return limitVideoSearchKeyword("汽车" + trimmedKeyword);
    }

    private boolean isVehicleContext(String text) {
        if (text == null) return false;
        return text.contains("车")
            || text.contains("汽车")
            || text.contains("车辆")
            || text.contains("车载");
    }

    private boolean hasVehicleQualifier(String keyword) {
        return keyword.contains("汽车")
            || keyword.contains("车载")
            || keyword.contains("车辆")
            || keyword.contains("车用")
            || keyword.contains("车内")
            || keyword.contains("车机");
    }

    private String limitVideoSearchKeyword(String keyword) {
        return keyword.length() > 30 ? keyword.substring(0, 30) : keyword;
    }

    /* 从缓冲中提取视频搜索关键词，返回 null 表示未匹配 */
    private String tryParseVideoSearch(String buffer) {
        Pattern p = Pattern.compile(
            "\\[VIDEO_SEARCH:([^\\]]+)\\]", Pattern.CASE_INSENSITIVE);
        Matcher m = p.matcher(buffer);
        if (m.find()) {
            String keyword = m.group(1).trim(); // 提取关键词并去除首尾空格
            if (keyword.isEmpty()) return null;  // 空关键词视为无效
            return limitVideoSearchKeyword(keyword);
        }
        return null;
    }
}
