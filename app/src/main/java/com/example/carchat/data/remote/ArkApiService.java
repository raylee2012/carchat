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
import java.util.concurrent.TimeUnit;

import android.util.Log;

public class ArkApiService {
    private static final String TAG = "ArkApiService";
    private static final String BASE_URL = "https://ark.cn-beijing.volces.com/api/v3";
    private final OkHttpClient client;
    private final Gson gson = new Gson();
    private String apiKey;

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

    public void streamChat(ChatRequest request, StreamCallback callback) {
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
        factory.newEventSource(httpRequest, new EventSourceListener() {
            private final StringBuilder contentBuilder = new StringBuilder();
            private boolean completed = false;

            @Override
            public void onEvent(@NotNull EventSource eventSource, @Nullable String id,
                                @Nullable String type, @NotNull String data) {
                Log.d(TAG, "SSE onEvent: type=" + type + ", data=" + data);
                if ("[DONE]".equals(data) || completed) {
                    if (!completed) {
                        completed = true;
                        callback.onComplete();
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
                            Log.w(TAG, "SSE output_text.delta event missing delta field");
                        }
                    } else if ("response.completed".equals(typeStr)) {
                        Log.d(TAG, "SSE response.completed, contentBuilderLen=" + contentBuilder.length());
                        if (!completed) {
                            completed = true;
                            callback.onComplete();
                        }
                    } else if ("response.created".equals(typeStr) || "response.in_progress".equals(typeStr)) {
                        // Ignore lifecycle events
                        Log.d(TAG, "SSE lifecycle: " + typeStr);
                    } else {
                        Log.w(TAG, "SSE unhandled type: " + typeStr + " data=" + data);
                    }

                    // 检测 tool_calls（兼容 chat.completions 格式或 Responses API 中的工具事件）
                    if (obj.has("tool_calls")) {
                        Log.d(TAG, "SSE has tool_calls");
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
                                    callback.onStreamContent(delta.getContent());
                                }
                            }
                        }
                    }
                } catch (Exception e) {
                    Log.e(TAG, "SSE parse error: " + e.getMessage() + ", raw data=" + data, e);
                }
            }

            @Override
            public void onFailure(@NotNull EventSource eventSource,
                                  @Nullable Throwable t, @Nullable Response response) {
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
            }

            @Override
            public void onClosed(@NotNull EventSource eventSource) {
                // Normal close, don't trigger callback if already completed
            }
        });
    }

    public interface StreamCallback {
        void onStreamContent(String delta);
        void onToolCalls(java.util.List<com.example.carchat.data.remote.dto.ChatResponse.ToolCall> toolCalls);
        void onComplete();
        void onError(String error);
    }
}
