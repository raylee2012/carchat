package com.example.carchat.domain.usecase;

import android.os.Handler;
import android.os.Looper;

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
    }

    public void execute(String sessionId, String userText, String contentType,
                        boolean webSearch, FunctionCallCallback callback) {
        List<Map<String, Object>> input = new ArrayList<>();
        input.add(Map.of("role", "user", "content", userText));

        String systemPrompt = buildSystemPrompt();
        JsonArray tools = toolRegistry.toApiSchema();

        ChatRequest request = new ChatRequest(
            "doubao-pro-32k-240615",
            systemPrompt,
            input,
            tools,
            webSearch,
            true
        );

        apiService.streamChat(request, new ArkApiService.StreamCallback() {
            private final StringBuilder contentBuilder = new StringBuilder();
            private List<ChatResponse.ToolCall> pendingToolCalls = null;

            @Override
            public void onStreamContent(String delta) {
                contentBuilder.append(delta);
                mainHandler.post(() -> callback.onStreamContent(delta));
            }

            @Override
            public void onToolCalls(List<ChatResponse.ToolCall> toolCalls) {
                pendingToolCalls = toolCalls;
            }

            @Override
            public void onComplete() {
                if (pendingToolCalls != null && !pendingToolCalls.isEmpty()) {
                    handleToolCalls(sessionId, pendingToolCalls, input, webSearch, callback);
                } else {
                    Message finalMsg = new Message(
                        java.util.UUID.randomUUID().toString(),
                        sessionId, "assistant", "text",
                        contentBuilder.toString(), null,
                        System.currentTimeMillis()
                    );
                    mainHandler.post(() -> callback.onComplete(finalMsg));
                }
            }

            @Override
            public void onError(String error) {
                mainHandler.post(() -> callback.onError(error));
            }
        });
    }

    private void handleToolCalls(String sessionId, List<ChatResponse.ToolCall> apiToolCalls,
                                 List<Map<String, Object>> conversation,
                                 boolean webSearch, FunctionCallCallback callback) {
        // 构建 assistant tool_calls 消息
        JsonObject assistantMsg = new JsonObject();
        assistantMsg.addProperty("role", "assistant");
        assistantMsg.add("tool_calls", gson.toJsonTree(apiToolCalls));
        conversation.add(gson.fromJson(assistantMsg, Map.class));

        // 执行所有工具（静默模式）
        for (ChatResponse.ToolCall tc : apiToolCalls) {
            ToolDefinition def = toolRegistry.getTool(tc.getFunction().getName());
            ToolResult result;
            if (def == null) {
                result = new ToolResult(tc.getId(), tc.getFunction().getName(),
                    ToolResult.Status.ERROR, "未知工具");
            } else {
                try {
                    result = def.getExecutor().execute(tc.getFunction().getArguments());
                } catch (Exception e) {
                    result = new ToolResult(tc.getId(), tc.getFunction().getName(),
                        ToolResult.Status.ERROR, "执行失败: " + e.getMessage());
                }
            }

            JsonObject toolMsg = new JsonObject();
            toolMsg.addProperty("role", "tool");
            toolMsg.addProperty("tool_call_id", tc.getId());
            toolMsg.addProperty("content", result.getContent());
            conversation.add(gson.fromJson(toolMsg, Map.class));
        }

        // 再次请求模型获取最终总结
        ChatRequest request = new ChatRequest(
            "doubao-pro-32k-240615",
            buildSystemPrompt(),
            conversation,
            toolRegistry.toApiSchema(),
            webSearch,
            true
        );

        apiService.streamChat(request, new ArkApiService.StreamCallback() {
            private final StringBuilder finalContent = new StringBuilder();

            @Override
            public void onStreamContent(String delta) {
                finalContent.append(delta);
                mainHandler.post(() -> callback.onStreamContent(delta));
            }

            @Override
            public void onToolCalls(List<ChatResponse.ToolCall> toolCalls) {
                // 静默模式下不应再次出现 tool_calls
            }

            @Override
            public void onComplete() {
                Message finalMsg = new Message(
                    java.util.UUID.randomUUID().toString(),
                    sessionId, "assistant", "text",
                    finalContent.toString(), null,
                    System.currentTimeMillis()
                );
                mainHandler.post(() -> callback.onComplete(finalMsg));
            }

            @Override
            public void onError(String error) {
                mainHandler.post(() -> callback.onError(error));
            }
        });
    }

    private String buildSystemPrompt() {
        StringBuilder sb = new StringBuilder();
        sb.append("你是一个车载智能助手。你可以调用以下本地功能来帮助用户：\n\n");
        sb.append("规则：\n");
        sb.append("1. 对于车辆控制类操作（空调、车窗、座椅、驾驶模式、导航、媒体），必须向用户展示执行计划并等待确认\n");
        sb.append("2. 对于查询类操作（车辆状态、天气、设置查询），可直接执行\n");
        sb.append("3. 如果某个步骤被用户拒绝，请根据已执行结果重新规划或终止\n");
        sb.append("4. 多步骤任务中，优先并行执行无依赖的步骤\n");
        return sb.toString();
    }
}
