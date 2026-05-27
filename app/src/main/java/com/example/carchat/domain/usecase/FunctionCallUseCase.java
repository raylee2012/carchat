package com.example.carchat.domain.usecase;

import android.os.Handler;
import android.os.Looper;
import android.util.Log;

import com.example.carchat.data.local.ToolRegistry;
import com.example.carchat.data.remote.ArkApiService;
import com.example.carchat.data.remote.dto.ChatRequest;
import com.example.carchat.data.remote.dto.ChatResponse;
import com.example.carchat.domain.model.Message;
import com.example.carchat.domain.model.ToolCall;
import com.example.carchat.domain.model.ToolCallDecision;
import com.example.carchat.domain.model.ToolResult;
import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

import javax.inject.Inject;

public class FunctionCallUseCase {

    private static final String TAG = "FunctionCall";
    private static final int MAX_TOOL_ROUNDS = 5;
    private final ArkApiService apiService;
    private final ToolRegistry toolRegistry;
    private final Gson gson = new Gson();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    @Inject
    public FunctionCallUseCase(ArkApiService apiService, ToolRegistry toolRegistry) {
        this.apiService = apiService;
        this.toolRegistry = toolRegistry;
    }

    public interface FunctionCallCallback {
        void onToolPlan(List<ToolCall> plan, Consumer<List<ToolCallDecision>> onDecision);
        void onStreamContent(String delta);
        void onComplete(Message finalMessage);
        void onError(String error);
        default void onResponseId(String responseId) {}
        default void onToolExecutionStarted() {}
    }

    private String firstResponseId;

    public void execute(String sessionId, String previousResponseId,
                        String userText, String contentType,
                        boolean webSearch, FunctionCallCallback callback) {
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

        ChatRequest request = new ChatRequest(
            ArkApiService.MODEL_ID,
            null,
            input,
            previousResponseId,
            tools,
            webSearch,
            true,
            true
        );

        apiService.streamChat(request, new ArkApiService.StreamCallback() {
            private final StringBuilder contentBuilder = new StringBuilder();
            private List<ChatResponse.ToolCall> pendingToolCalls = null;

            @Override
            public void onStreamContent(String delta) {
                Log.d(TAG, "onStreamContent: delta=" + delta);
                contentBuilder.append(delta);
                mainHandler.post(() -> callback.onStreamContent(delta));
            }

            @Override
            public void onToolCalls(List<ChatResponse.ToolCall> toolCalls) {
                Log.d(TAG, "onToolCalls: count=" + toolCalls.size());
                pendingToolCalls = toolCalls;
            }

            @Override
            public void onComplete() {
                Log.d(TAG, "onComplete: contentBuilderLen=" + contentBuilder.length() + " pendingToolCalls=" + (pendingToolCalls != null));
                if (pendingToolCalls != null && !pendingToolCalls.isEmpty()) {
                    if (hasHighSensitivity(pendingToolCalls)) {
                        List<ToolCall> plan = convertToDomainToolCalls(pendingToolCalls);
                        Log.d(TAG, "onComplete: showing plan for " + plan.size() + " HIGH-sensitivity tools");
                        mainHandler.post(() -> callback.onToolPlan(plan, decisions -> {
                            List<ChatResponse.ToolCall> approvedApiCalls = filterApproved(pendingToolCalls, decisions);
                            if (!approvedApiCalls.isEmpty()) {
                                handleToolCalls(sessionId, approvedApiCalls, firstResponseId, webSearch, callback);
                            } else {
                                Message cancelMsg = new Message(
                                    java.util.UUID.randomUUID().toString(),
                                    sessionId, "assistant", "text",
                                    "????????, null,
                                    System.currentTimeMillis()
                                );
                                mainHandler.post(() -> callback.onComplete(cancelMsg));
                            }
                        }));
                    } else {
                        handleToolCalls(sessionId, pendingToolCalls, firstResponseId, webSearch, callback);
                    }
                } else {
                    Message finalMsg = new Message(
                        java.util.UUID.randomUUID().toString(),
                        sessionId, "assistant", "text",
                        contentBuilder.toString(), null,
                        System.currentTimeMillis()
                    );
                    Log.d(TAG, "onComplete finalMsg content=" + finalMsg.getContent());
                    mainHandler.post(() -> callback.onComplete(finalMsg));
                }
            }

            @Override
            public void onResponseId(String responseId) {
                Log.d(TAG, "firstRequest onResponseId: " + responseId);
                firstResponseId = responseId;
                mainHandler.post(() -> callback.onResponseId(responseId));
            }

            @Override
            public void onError(String error) {
                Log.e(TAG, "onError: " + error);
                mainHandler.post(() -> callback.onError(error));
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
                                 String previousResponseId,
                                 boolean webSearch, FunctionCallCallback callback) {
        Log.d(TAG, "handleToolCalls: count=" + apiToolCalls.size() + " previousResponseId=" + previousResponseId);
        mainHandler.post(() -> callback.onToolExecutionStarted());

        List<Map<String, Object>> secondInput = new ArrayList<>();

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
                    ToolResult.Status.ERROR, "??????");
            } else {
                try {
                    result = def.getExecutor().execute(args);
                } catch (Exception e) {
                    result = new ToolResult(tc.getId(), tc.getFunction().getName(),
                        ToolResult.Status.ERROR, "??????: " + e.getMessage());
                }
            }
            Log.d(TAG, "toolResult: " + tc.getFunction().getName() + " -> " + result.getContent());

            JsonObject outputObj = new JsonObject();
            outputObj.addProperty("type", "function_call_output");
            outputObj.addProperty("call_id", tc.getId());
            outputObj.addProperty("output", result.getContent());
            secondInput.add(gson.fromJson(outputObj, Map.class));
        }

        ChatRequest request = new ChatRequest(
            ArkApiService.MODEL_ID,
            null,
            secondInput,
            previousResponseId,
            null,
            webSearch,
            true,
            true
        );
        Log.d(TAG, "secondRound request: " + gson.toJson(request));

        apiService.streamChat(request, new ArkApiService.StreamCallback() {
            private final StringBuilder finalContent = new StringBuilder();

            @Override
            public void onStreamContent(String delta) {
                Log.d(TAG, "secondRound onStreamContent: delta=" + delta);
                finalContent.append(delta);
                mainHandler.post(() -> callback.onStreamContent(delta));
            }

            @Override
            public void onToolCalls(List<ChatResponse.ToolCall> toolCalls) {
                Log.w(TAG, "secondRound unexpected tool_calls");
            }

            @Override
            public void onComplete() {
                Log.d(TAG, "secondRound onComplete: len=" + finalContent.length());
                Message finalMsg = new Message(
                    java.util.UUID.randomUUID().toString(),
                    sessionId, "assistant", "text",
                    finalContent.toString(), null,
                    System.currentTimeMillis()
                );
                mainHandler.post(() -> callback.onComplete(finalMsg));
            }

            @Override
            public void onResponseId(String responseId) {
                Log.d(TAG, "secondRequest onResponseId: " + responseId);
                mainHandler.post(() -> callback.onResponseId(responseId));
            }

            @Override
            public void onError(String error) {
                Log.e(TAG, "secondRound onError: " + error);
                mainHandler.post(() -> callback.onError(error));
            }
        });
    }

    private String buildSystemPrompt() {
        StringBuilder sb = new StringBuilder();
        sb.append("????????????????????????????????????????????????n");
        sb.append("????????????????????????????????????????24??????n");
        return sb.toString();
    }
}

