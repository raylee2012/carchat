package com.example.carchat.data.remote;

import com.example.carchat.data.remote.dto.ChatRequest;
import com.google.gson.Gson;

import okhttp3.Call;
import okhttp3.Callback;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;
import okhttp3.ResponseBody;
import okhttp3.sse.EventSource;
import okhttp3.sse.EventSourceListener;
import okhttp3.sse.EventSources;

import org.jetbrains.annotations.NotNull;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.concurrent.TimeUnit;

import android.util.Log;

public class ArkApiService {
    private static final String TAG = "ArkApiService";
    private static final String BASE_URL = "https://ark.cn-beijing.volces.com/api/v3";
    public static final String MODEL_ID = "doubao-seed-1-8-251228";
    private final OkHttpClient client;
    private final Gson gson = new Gson();
    private String apiKey;
    /* 当前 SSE EventSource 引用，用于取消流 */
    private okhttp3.sse.EventSource currentEventSource;
    /* 主动取消标记：防止取消 SSE 时 onFailure 触发错误回调 */
    private volatile boolean streamCancelled;

    public ArkApiService(String apiKey) {
        this.apiKey = apiKey;
        this.client = new OkHttpClient.Builder()
            .connectTimeout(30, TimeUnit.SECONDS)
            .readTimeout(60, TimeUnit.SECONDS)
            .writeTimeout(30, TimeUnit.SECONDS)
            .build();
    }

    public void setApiKey(String apiKey) {
        this.apiKey = apiKey;
    }

    /* 取消当前 SSE 流 */
    public void cancelCurrentStream() {
        if (currentEventSource != null) {
            streamCancelled = true;  // 先标记再取消，防止 onFailure 传播错误
            ((okhttp3.internal.sse.RealEventSource) currentEventSource).cancel();
            currentEventSource = null;
        }
    }

    public void streamChat(ChatRequest request, StreamCallback callback) {
        streamCancelled = false;  // 重置取消标记，供新流使用
        String json = gson.toJson(request);
        Log.d(TAG, "streamChat request: " + json);
        RequestBody body = RequestBody.create(json, MediaType.parse("application/json"));
        Request httpRequest = new Request.Builder()
            .url(BASE_URL + "/responses")
            .addHeader("Authorization", "Bearer " + apiKey)
            .addHeader("Content-Type", "application/json")
            .addHeader("Accept", "text/event-stream")
            .post(body)
            .build();

        EventSource.Factory factory = EventSources.createFactory(client);
        currentEventSource = factory.newEventSource(httpRequest, new EventSourceListener() {
            private final StringBuilder contentBuilder = new StringBuilder();
            private final Map<String, PendingFunctionCall> pendingCalls = new LinkedHashMap<>();
            private boolean completed = false;

            @Override
            public void onEvent(@NotNull EventSource eventSource, @Nullable String id,
                                @Nullable String type, @NotNull String data) {
                Log.d(TAG, "SSE onEvent: type=" + type + ", data=" + data);
                if ("[DONE]".equals(data) || completed) {
                    if (!completed) {
                        completed = true;
                        emitToolCallsAndComplete(callback);
                    }
                    return;
                }
                try {
                    com.google.gson.JsonObject obj = gson.fromJson(data, com.google.gson.JsonObject.class);
                    String typeStr = obj.has("type") ? obj.get("type").getAsString() : "";
                    Log.d(TAG, "SSE parsed typeStr=" + typeStr + " keys=" + obj.keySet());

                    if ("response.output_text.delta".equals(typeStr)) {
                        if (obj.has("delta")) {
                            String delta = obj.get("delta").getAsString();
                            Log.d(TAG, "SSE output_text.delta=" + delta);
                            if (delta != null && !delta.isEmpty()) {
                                contentBuilder.append(delta);
                                callback.onStreamContent(delta);
                            }
                        } else {
                            Log.w(TAG, "SSE output_text event missing delta field");
                        }
                    } else if ("response.reasoning_summary_text.delta".equals(typeStr)) {
                        if (obj.has("delta")) {
                            String delta = obj.get("delta").getAsString();
                            Log.d(TAG, "SSE reasoning_summary_text.delta=" + delta);
                            if (delta != null && !delta.isEmpty()) {
                                callback.onReasoningContent(delta);
                            }
                        } else {
                            Log.w(TAG, "SSE reasoning_summary_text event missing delta field");
                        }
                    } else if ("response.reasoning_summary_text.done".equals(typeStr)
                            || "response.output_item.done".equals(typeStr)) {
                        String reasoningText = extractReasoningText(obj);
                        if (reasoningText != null && !reasoningText.isEmpty()) {
                            Log.d(TAG, "SSE reasoning summary text=" + reasoningText);
                            callback.onReasoningContent(reasoningText);
                        } else {
                            Log.d(TAG, "SSE lifecycle: " + typeStr);
                        }
                    } else if ("response.output_item.added".equals(typeStr)) {
                        if (obj.has("item") && obj.get("item").isJsonObject()) {
                            com.google.gson.JsonObject item = obj.get("item").getAsJsonObject();
                            String itemType = item.has("type") ? item.get("type").getAsString() : "";
                            if ("function_call".equals(itemType)) {
                                String itemId = item.has("id") ? item.get("id").getAsString() : "";
                                String callId = item.has("call_id") ? item.get("call_id").getAsString() : "";
                                String fname = item.has("name") ? item.get("name").getAsString() : "";
                                Log.d(TAG, "SSE function_call added: name=" + fname + " itemId=" + itemId + " callId=" + callId);
                                PendingFunctionCall pending = new PendingFunctionCall();
                                pending.callId = callId;
                                pending.name = fname;
                                pendingCalls.put(itemId, pending);
                            } else {
                                Log.d(TAG, "SSE output_item.added: itemType=" + itemType);
                            }
                        }
                    } else if ("response.function_call_arguments.delta".equals(typeStr)) {
                        if (obj.has("delta")) {
                            String delta = obj.get("delta").getAsString();
                            Log.d(TAG, "SSE function_call_arguments.delta=" + delta);
                            if (delta != null && !delta.isEmpty()) {
                                String itemId = obj.has("item_id") ? obj.get("item_id").getAsString() : "";
                                PendingFunctionCall pending = itemId.isEmpty() ? null : pendingCalls.get(itemId);
                                if (pending == null && !pendingCalls.isEmpty()) {
                                    pending = pendingCalls.values().iterator().next();
                                }
                                if (pending != null) {
                                    pending.arguments.append(delta);
                                }
                            }
                        }
                    } else if ("response.completed".equals(typeStr)) {
                        Log.d(TAG, "SSE response.completed, contentBuilderLen=" + contentBuilder.length() + " pendingCalls=" + pendingCalls.size());
                        if (!completed) {
                            completed = true;
                            emitToolCallsAndComplete(callback);
                        }
                    } else if ("response.created".equals(typeStr)) {
                        Log.d(TAG, "SSE lifecycle: " + typeStr);
                        if (obj.has("response") && obj.get("response").isJsonObject()) {
                            com.google.gson.JsonObject respObj = obj.get("response").getAsJsonObject();
                            if (respObj.has("id")) {
                                String respId = respObj.get("id").getAsString();
                                Log.d(TAG, "SSE response.id=" + respId);
                                callback.onResponseId(respId);
                            }
                        }
                    } else if ("response.in_progress".equals(typeStr)
                            || "response.reasoning_summary_part.added".equals(typeStr)
                            || "response.function_call_arguments.done".equals(typeStr)) {
                        Log.d(TAG, "SSE lifecycle: " + typeStr);
                    } else {
                        Log.w(TAG, "SSE unhandled type: " + typeStr + " data=" + data);
                    }

                    if (obj.has("tool_calls")) {
                        Log.d(TAG, "SSE has top-level tool_calls");
                        java.lang.reflect.Type listType = new com.google.gson.reflect.TypeToken<java.util.List<com.example.carchat.data.remote.dto.ChatResponse.ToolCall>>(){}.getType();
                        java.util.List<com.example.carchat.data.remote.dto.ChatResponse.ToolCall> toolCalls = gson.fromJson(obj.get("tool_calls"), listType);
                        if (toolCalls != null && !toolCalls.isEmpty()) {
                            callback.onToolCalls(toolCalls);
                        }
                    } else if (obj.has("choices")) {
                        Log.d(TAG, "SSE has choices (chat.completions format)");
                        com.example.carchat.data.remote.dto.ChatResponse response = gson.fromJson(data, com.example.carchat.data.remote.dto.ChatResponse.class);
                        if (response != null && response.getChoices() != null && !response.getChoices().isEmpty()) {
                            com.example.carchat.data.remote.dto.ChatResponse.Choice choice = response.getChoices().get(0);
                            if (choice != null && choice.getDelta() != null) {
                                com.example.carchat.data.remote.dto.ChatResponse.Delta delta = choice.getDelta();
                                if (delta.getToolCalls() != null && !delta.getToolCalls().isEmpty()) {
                                    callback.onToolCalls(delta.getToolCalls());
                                } else if (delta.getContent() != null) {
                                    contentBuilder.append(delta.getContent());
                                    callback.onStreamContent(delta.getContent());
                                }
                            }
                        }
                    }
                } catch (Exception e) {
                    Log.e(TAG, "SSE parse error: " + e.getMessage() + ", raw data=" + data, e);
                }
            }

            private void emitToolCallsAndComplete(StreamCallback callback) {
                if (!pendingCalls.isEmpty()) {
                    Log.d(TAG, "SSE emitting pendingCalls: count=" + pendingCalls.size());
                    java.util.List<com.example.carchat.data.remote.dto.ChatResponse.ToolCall> toolCalls = new java.util.ArrayList<>();
                    for (PendingFunctionCall pending : pendingCalls.values()) {
                        com.example.carchat.data.remote.dto.ChatResponse.ToolCall tc = new com.example.carchat.data.remote.dto.ChatResponse.ToolCall();
                        tc.setId(pending.callId != null ? pending.callId : "");
                        tc.setType("function");
                        com.example.carchat.data.remote.dto.ChatResponse.ToolCall.Function func = new com.example.carchat.data.remote.dto.ChatResponse.ToolCall.Function();
                        func.setName(pending.name != null ? pending.name : "");
                        func.setArguments(pending.arguments.toString());
                        tc.setFunction(func);
                        toolCalls.add(tc);
                    }
                    callback.onToolCalls(toolCalls);
                }
                callback.onComplete();
                currentEventSource = null;
            }

            @Override
            public void onFailure(@NotNull EventSource eventSource,
                                  @Nullable Throwable t, @Nullable Response response) {
                /* 主动取消时不触发错误回调 */
                if (streamCancelled) {
                    currentEventSource = null;
                    return;
                }
                Log.e(TAG, "SSE onFailure: t=" + t + ", response=" + response);
                String errorMsg;
                if (t != null) {
                    errorMsg = t.getMessage();
                    Log.e(TAG, "SSE failure Throwable", t);
                } else if (response != null) {
                    try {
                        String bodyStr = response.body() != null ? response.body().string() : "null";
                        errorMsg = "HTTP " + response.code() + ": " + bodyStr;
                        Log.e(TAG, "SSE failure response body: " + bodyStr);
                    } catch (IOException e) {
                        errorMsg = "HTTP " + response.code();
                        Log.e(TAG, "SSE failure read body error", e);
                    }
                } else {
                    errorMsg = "Unknown error";
                }
                callback.onError(errorMsg);
                currentEventSource = null;
            }

            @Override
            public void onClosed(@NotNull EventSource eventSource) {
                currentEventSource = null;
            }
        });
    }

    static String extractReasoningText(com.google.gson.JsonObject obj) {
        if (obj == null) {
            return null;
        }
        if (obj.has("delta") && obj.get("delta").isJsonPrimitive()) {
            return obj.get("delta").getAsString();
        }
        if (obj.has("text") && obj.get("text").isJsonPrimitive()) {
            return obj.get("text").getAsString();
        }
        if (obj.has("item") && obj.get("item").isJsonObject()) {
            com.google.gson.JsonObject item = obj.get("item").getAsJsonObject();
            String itemType = item.has("type") && item.get("type").isJsonPrimitive()
                ? item.get("type").getAsString()
                : "";
            if (!"reasoning".equals(itemType)) {
                return null;
            }
            String fromSummary = extractReasoningSummaryArray(item);
            if (fromSummary != null && !fromSummary.isEmpty()) {
                return fromSummary;
            }
            if (item.has("content") && item.get("content").isJsonArray()) {
                String fromContent = extractTextFromArray(item.get("content").getAsJsonArray());
                if (fromContent != null && !fromContent.isEmpty()) {
                    return fromContent;
                }
            }
        }
        return null;
    }

    private static String extractReasoningSummaryArray(com.google.gson.JsonObject item) {
        if (!item.has("summary") || !item.get("summary").isJsonArray()) {
            return null;
        }
        return extractTextFromArray(item.get("summary").getAsJsonArray());
    }

    private static String extractTextFromArray(com.google.gson.JsonArray array) {
        StringBuilder builder = new StringBuilder();
        for (com.google.gson.JsonElement element : array) {
            if (!element.isJsonObject()) {
                continue;
            }
            com.google.gson.JsonObject part = element.getAsJsonObject();
            if (part.has("text") && part.get("text").isJsonPrimitive()) {
                builder.append(part.get("text").getAsString());
            }
        }
        return builder.length() == 0 ? null : builder.toString();
    }

    private static class PendingFunctionCall {
        String callId;
        String name;
        StringBuilder arguments = new StringBuilder();
    }

    public interface StreamCallback {
        void onStreamContent(String delta);
        void onToolCalls(java.util.List<com.example.carchat.data.remote.dto.ChatResponse.ToolCall> toolCalls);
        void onComplete();
        void onError(String error);
        default void onResponseId(String responseId) {}
        default void onReasoningContent(String delta) {}
    }
}
