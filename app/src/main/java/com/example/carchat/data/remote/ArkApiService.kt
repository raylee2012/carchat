package com.example.carchat.data.remote

import android.util.Log
import com.example.carchat.data.remote.dto.ChatRequest
import com.example.carchat.data.remote.dto.ChatResponse
import com.google.gson.Gson
import com.google.gson.JsonArray
import com.google.gson.JsonObject
import com.google.gson.reflect.TypeToken
import okhttp3.OkHttpClient
import okhttp3.Request
import okhttp3.Response
import okhttp3.MediaType.Companion.toMediaTypeOrNull
import okhttp3.RequestBody.Companion.toRequestBody
import okhttp3.sse.EventSource
import okhttp3.sse.EventSourceListener
import okhttp3.sse.EventSources
import java.io.IOException
import java.util.LinkedHashMap
import java.util.concurrent.TimeUnit

open class ArkApiService(
    private var apiKey: String,
) {
    private val client: OkHttpClient = OkHttpClient.Builder()
        .connectTimeout(30, TimeUnit.SECONDS)
        .readTimeout(60, TimeUnit.SECONDS)
        .writeTimeout(30, TimeUnit.SECONDS)
        .build()
    private val gson = Gson()

    @Volatile
    private var streamCancelled = false
    private var currentEventSource: EventSource? = null

    open fun setApiKey(apiKey: String) {
        this.apiKey = apiKey
    }

    open fun cancelCurrentStream() {
        currentEventSource?.let { eventSource ->
            streamCancelled = true
            eventSource.cancel()
            currentEventSource = null
        }
    }

    open fun streamChat(request: ChatRequest, callback: StreamCallback) {
        streamCancelled = false
        val json = gson.toJson(request)
        Log.d(TAG, "streamChat request: $json")
        val body = json.toRequestBody("application/json".toMediaTypeOrNull())
        val httpRequest = Request.Builder()
            .url("$BASE_URL/responses")
            .addHeader("Authorization", "Bearer $apiKey")
            .addHeader("Content-Type", "application/json")
            .addHeader("Accept", "text/event-stream")
            .post(body)
            .build()

        val factory = EventSources.createFactory(client)
        currentEventSource = factory.newEventSource(httpRequest, object : EventSourceListener() {
            private val contentBuilder = StringBuilder()
            private val reasoningBuilder = StringBuilder()
            private val pendingCalls = LinkedHashMap<String, PendingFunctionCall>()
            private var completed = false

            override fun onEvent(eventSource: EventSource, id: String?, type: String?, data: String) {
                Log.d(TAG, "SSE onEvent: type=$type, data=$data")
                if (data == "[DONE]" || completed) {
                    if (!completed) {
                        completed = true
                        emitToolCallsAndComplete(callback)
                    }
                    return
                }

                try {
                    val obj = gson.fromJson(data, JsonObject::class.java)
                    val typeStr = if (obj.has("type")) obj.get("type").asString else ""
                    Log.d(TAG, "SSE parsed typeStr=$typeStr keys=${obj.keySet()}")

                    when (typeStr) {
                        "response.output_text.delta" -> handleOutputTextDelta(obj, callback)
                        "response.reasoning_summary_text.delta" -> handleReasoningDelta(obj, callback)
                        "response.reasoning_summary_text.done",
                        "response.output_item.done" -> handleReasoningDone(typeStr, obj, callback)
                        "response.output_item.added" -> handleOutputItemAdded(obj)
                        "response.function_call_arguments.delta" -> handleFunctionArgumentsDelta(obj)
                        "response.completed" -> {
                            Log.d(
                                TAG,
                                "SSE response.completed, contentBuilderLen=${contentBuilder.length} pendingCalls=${pendingCalls.size}",
                            )
                            if (!completed) {
                                completed = true
                                emitToolCallsAndComplete(callback)
                            }
                        }
                        "response.created" -> handleResponseCreated(obj, callback)
                        "response.in_progress",
                        "response.reasoning_summary_part.added",
                        "response.function_call_arguments.done" -> Log.d(TAG, "SSE lifecycle: $typeStr")
                        else -> Log.w(TAG, "SSE unhandled type: $typeStr data=$data")
                    }

                    handleLegacyToolFormats(obj, data, callback)
                } catch (e: Exception) {
                    Log.e(TAG, "SSE parse error: ${e.message}, raw data=$data", e)
                }
            }

            private fun handleOutputTextDelta(obj: JsonObject, callback: StreamCallback) {
                if (obj.has("delta")) {
                    val delta = obj.get("delta").asString
                    Log.d(TAG, "SSE output_text.delta=$delta")
                    if (delta.isNotEmpty()) {
                        contentBuilder.append(delta)
                        callback.onStreamContent(delta)
                    }
                } else {
                    Log.w(TAG, "SSE output_text event missing delta field")
                }
            }

            private fun handleReasoningDelta(obj: JsonObject, callback: StreamCallback) {
                if (obj.has("delta")) {
                    val delta = obj.get("delta").asString
                    Log.d(TAG, "SSE reasoning_summary_text.delta=$delta")
                    if (delta.isNotEmpty()) {
                        reasoningBuilder.append(delta)
                        callback.onReasoningContent(delta)
                    }
                } else {
                    Log.w(TAG, "SSE reasoning_summary_text event missing delta field")
                }
            }

            private fun handleReasoningDone(typeStr: String, obj: JsonObject, callback: StreamCallback) {
                val reasoningText = extractReasoningText(obj)
                if (!reasoningText.isNullOrEmpty()) {
                    val dedupedText = dedupeReasoningTextForAppend(reasoningBuilder.toString(), reasoningText)
                    Log.d(TAG, "SSE reasoning summary text=$reasoningText deduped=$dedupedText")
                    if (dedupedText.isNotEmpty()) {
                        reasoningBuilder.append(dedupedText)
                        callback.onReasoningContent(dedupedText)
                    }
                } else {
                    Log.d(TAG, "SSE lifecycle: $typeStr")
                }
            }

            private fun handleOutputItemAdded(obj: JsonObject) {
                if (!obj.has("item") || !obj.get("item").isJsonObject) return
                val item = obj.getAsJsonObject("item")
                val itemType = if (item.has("type")) item.get("type").asString else ""
                if (itemType == "function_call") {
                    val itemId = if (item.has("id")) item.get("id").asString else ""
                    val callId = if (item.has("call_id")) item.get("call_id").asString else ""
                    val functionName = if (item.has("name")) item.get("name").asString else ""
                    Log.d(TAG, "SSE function_call added: name=$functionName itemId=$itemId callId=$callId")
                    pendingCalls[itemId] = PendingFunctionCall(callId, functionName)
                } else {
                    Log.d(TAG, "SSE output_item.added: itemType=$itemType")
                }
            }

            private fun handleFunctionArgumentsDelta(obj: JsonObject) {
                if (!obj.has("delta")) return
                val delta = obj.get("delta").asString
                Log.d(TAG, "SSE function_call_arguments.delta=$delta")
                if (delta.isEmpty()) return

                val itemId = if (obj.has("item_id")) obj.get("item_id").asString else ""
                var pending = if (itemId.isEmpty()) null else pendingCalls[itemId]
                if (pending == null && pendingCalls.isNotEmpty()) {
                    pending = pendingCalls.values.iterator().next()
                }
                pending?.arguments?.append(delta)
            }

            private fun handleResponseCreated(obj: JsonObject, callback: StreamCallback) {
                Log.d(TAG, "SSE lifecycle: response.created")
                if (obj.has("response") && obj.get("response").isJsonObject) {
                    val response = obj.getAsJsonObject("response")
                    if (response.has("id")) {
                        val responseId = response.get("id").asString
                        Log.d(TAG, "SSE response.id=$responseId")
                        callback.onResponseId(responseId)
                    }
                }
            }

            private fun handleLegacyToolFormats(obj: JsonObject, data: String, callback: StreamCallback) {
                if (obj.has("tool_calls")) {
                    Log.d(TAG, "SSE has top-level tool_calls")
                    val listType = object : TypeToken<List<ChatResponse.ToolCall>>() {}.type
                    val toolCalls: List<ChatResponse.ToolCall>? = gson.fromJson(obj.get("tool_calls"), listType)
                    if (!toolCalls.isNullOrEmpty()) {
                        callback.onToolCalls(toolCalls)
                    }
                } else if (obj.has("choices")) {
                    Log.d(TAG, "SSE has choices (chat.completions format)")
                    val response = gson.fromJson(data, ChatResponse::class.java)
                    val choice = response?.getChoices()?.firstOrNull()
                    val delta = choice?.getDelta()
                    when {
                        !delta?.getToolCalls().isNullOrEmpty() -> callback.onToolCalls(delta?.getToolCalls().orEmpty())
                        delta?.getContent() != null -> {
                            contentBuilder.append(delta.getContent())
                            callback.onStreamContent(delta.getContent().orEmpty())
                        }
                    }
                }
            }

            private fun emitToolCallsAndComplete(callback: StreamCallback) {
                if (pendingCalls.isNotEmpty()) {
                    Log.d(TAG, "SSE emitting pendingCalls: count=${pendingCalls.size}")
                    val toolCalls = pendingCalls.values.map { pending ->
                        val toolCall = ChatResponse.ToolCall()
                        toolCall.setId(pending.callId ?: "")
                        toolCall.setType("function")
                        val function = ChatResponse.ToolCall.Function()
                        function.setName(pending.name ?: "")
                        function.setArguments(pending.arguments.toString())
                        toolCall.setFunction(function)
                        toolCall
                    }
                    callback.onToolCalls(toolCalls)
                }
                callback.onComplete()
                currentEventSource = null
            }

            override fun onFailure(eventSource: EventSource, t: Throwable?, response: Response?) {
                if (streamCancelled) {
                    currentEventSource = null
                    return
                }
                Log.e(TAG, "SSE onFailure: t=$t, response=$response")
                val errorMsg = when {
                    t != null -> {
                        Log.e(TAG, "SSE failure Throwable", t)
                        t.message ?: "Unknown error"
                    }
                    response != null -> readFailureResponse(response)
                    else -> "Unknown error"
                }
                callback.onError(errorMsg)
                currentEventSource = null
            }

            override fun onClosed(eventSource: EventSource) {
                currentEventSource = null
            }
        })
    }

    interface StreamCallback {
        fun onStreamContent(delta: String)
        fun onToolCalls(toolCalls: List<ChatResponse.ToolCall>)
        fun onComplete()
        fun onError(error: String)
        fun onResponseId(responseId: String) = Unit
        fun onReasoningContent(delta: String) = Unit
    }

    private class PendingFunctionCall(
        var callId: String? = null,
        var name: String? = null,
        val arguments: StringBuilder = StringBuilder(),
    )

    companion object {
        private const val TAG = "ArkApiService"
        private const val BASE_URL = "https://ark.cn-beijing.volces.com/api/v3"
        const val MODEL_ID = "doubao-seed-1-8-251228"

        @JvmStatic
        fun extractReasoningText(obj: JsonObject?): String? {
            if (obj == null) return null
            if (obj.has("delta") && obj.get("delta").isJsonPrimitive) {
                return obj.get("delta").asString
            }
            if (obj.has("text") && obj.get("text").isJsonPrimitive) {
                return obj.get("text").asString
            }
            if (obj.has("item") && obj.get("item").isJsonObject) {
                val item = obj.getAsJsonObject("item")
                val itemType = if (item.has("type") && item.get("type").isJsonPrimitive) {
                    item.get("type").asString
                } else {
                    ""
                }
                if (itemType != "reasoning") return null

                val fromSummary = extractReasoningSummaryArray(item)
                if (!fromSummary.isNullOrEmpty()) return fromSummary

                if (item.has("content") && item.get("content").isJsonArray) {
                    val fromContent = extractTextFromArray(item.getAsJsonArray("content"))
                    if (!fromContent.isNullOrEmpty()) return fromContent
                }
            }
            return null
        }

        @JvmStatic
        fun dedupeReasoningTextForAppend(existing: String?, incoming: String?): String {
            if (incoming.isNullOrEmpty()) return ""
            if (existing.isNullOrEmpty()) return incoming
            if (existing.endsWith(incoming)) return ""
            if (incoming.startsWith(existing)) return incoming.substring(existing.length)
            return incoming
        }

        private fun extractReasoningSummaryArray(item: JsonObject): String? {
            if (!item.has("summary") || !item.get("summary").isJsonArray) return null
            return extractTextFromArray(item.getAsJsonArray("summary"))
        }

        private fun extractTextFromArray(array: JsonArray): String? {
            val builder = StringBuilder()
            for (element in array) {
                if (!element.isJsonObject) continue
                val part = element.asJsonObject
                if (part.has("text") && part.get("text").isJsonPrimitive) {
                    builder.append(part.get("text").asString)
                }
            }
            return if (builder.isEmpty()) null else builder.toString()
        }

        private fun readFailureResponse(response: Response): String = try {
            val bodyStr = response.body?.string() ?: "null"
            val errorMsg = "HTTP ${response.code}: $bodyStr"
            Log.e(TAG, "SSE failure response body: $bodyStr")
            errorMsg
        } catch (e: IOException) {
            Log.e(TAG, "SSE failure read body error", e)
            "HTTP ${response.code}"
        }
    }
}
