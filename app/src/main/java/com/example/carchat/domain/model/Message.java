package com.example.carchat.domain.model;

public class Message {
    private String id;
    private String sessionId;
    private String role;         // "user" | "assistant"
    private String contentType;  // "text" | "image" | "pdf" | "txt" | "video_search" | "navi_confirm"
    private String content;
    private String fileUrl;
    private long createdAt;
    private boolean isError;
    private boolean isStreaming;
    private String toolCallId;
    private java.util.List<ToolCall> toolCalls;
    private String mode;
    private String originalUserText;
    private transient java.util.function.Consumer<java.util.List<ToolCallDecision>> decisionConsumer;
    private transient String reasoningContent;
    private transient boolean reasoningExpanded;
    private transient boolean reasoningFinished;
    private transient boolean reasoningEnabled;
    private transient long reasoningStartTime;
    private transient long reasoningDurationMs;

    private static final int MAX_REASONING_CONTENT_LENGTH = 1000;
    private static final String REASONING_OMITTED_PREFIX = "...已省略较早的思考内容";

    public Message(String id, String sessionId, String role, String contentType,
                   String content, String fileUrl, long createdAt) {
        this.id = id;
        this.sessionId = sessionId;
        this.role = role;
        this.contentType = contentType;
        this.content = content;
        this.fileUrl = fileUrl;
        this.createdAt = createdAt;
    }

    public String getId() { return id; }
    public void setId(String id) { this.id = id; }
    public String getSessionId() { return sessionId; }
    public void setSessionId(String sessionId) { this.sessionId = sessionId; }
    public String getRole() { return role; }
    public void setRole(String role) { this.role = role; }
    public String getContentType() { return contentType; }
    public void setContentType(String contentType) { this.contentType = contentType; }
    public String getContent() { return content; }
    public void setContent(String content) { this.content = content; }
    public String getFileUrl() { return fileUrl; }
    public void setFileUrl(String fileUrl) { this.fileUrl = fileUrl; }
    public long getCreatedAt() { return createdAt; }
    public void setCreatedAt(long createdAt) { this.createdAt = createdAt; }
    public boolean isError() { return isError; }
    public void setError(boolean error) { isError = error; }
    public boolean isStreaming() { return isStreaming; }
    public void setStreaming(boolean streaming) { isStreaming = streaming; }
    public String getToolCallId() { return toolCallId; }
    public void setToolCallId(String toolCallId) { this.toolCallId = toolCallId; }
    public java.util.List<ToolCall> getToolCalls() { return toolCalls; }
    public void setToolCalls(java.util.List<ToolCall> toolCalls) { this.toolCalls = toolCalls; }
    public String getMode() { return mode; }
    public void setMode(String mode) { this.mode = mode; }
    public String getOriginalUserText() { return originalUserText; }
    public void setOriginalUserText(String originalUserText) { this.originalUserText = originalUserText; }
    public java.util.function.Consumer<java.util.List<ToolCallDecision>> getDecisionConsumer() { return decisionConsumer; }
    public void setDecisionConsumer(java.util.function.Consumer<java.util.List<ToolCallDecision>> decisionConsumer) { this.decisionConsumer = decisionConsumer; }
    public String getReasoningContent() { return reasoningContent; }
    public boolean hasReasoning() { return reasoningEnabled; }
    public boolean isReasoningExpanded() { return reasoningExpanded; }
    public void setReasoningExpanded(boolean reasoningExpanded) { this.reasoningExpanded = reasoningExpanded; }
    public boolean isReasoningFinished() { return reasoningFinished; }
    public boolean isReasoningEnabled() { return reasoningEnabled; }
    public long getReasoningStartTime() { return reasoningStartTime; }
    public long getReasoningDurationMs() { return reasoningDurationMs; }

    public void startReasoning(long nowMs) {
        reasoningEnabled = true;
        reasoningExpanded = true;
        reasoningFinished = false;
        reasoningStartTime = nowMs;
        reasoningDurationMs = 0;
    }

    public void appendReasoningContent(String delta) {
        if (delta == null || delta.isEmpty()) {
            return;
        }
        reasoningEnabled = true;
        String current = reasoningContent == null ? "" : reasoningContent;
        String combined = current + delta;
        if (combined.length() > MAX_REASONING_CONTENT_LENGTH) {
            int suffixLength = MAX_REASONING_CONTENT_LENGTH - REASONING_OMITTED_PREFIX.length();
            int startIndex = combined.length() - suffixLength;
            if (startIndex > 0 && Character.isLowSurrogate(combined.charAt(startIndex))) {
                startIndex++;
            }
            combined = REASONING_OMITTED_PREFIX + combined.substring(startIndex);
        }
        reasoningContent = combined;
    }

    public void finishReasoning(long nowMs) {
        reasoningEnabled = true;
        reasoningExpanded = false;
        reasoningFinished = true;
        reasoningDurationMs = Math.max(0, nowMs - reasoningStartTime);
    }

    public void clearReasoning() {
        reasoningContent = null;
        reasoningExpanded = false;
        reasoningFinished = false;
        reasoningEnabled = false;
        reasoningStartTime = 0;
        reasoningDurationMs = 0;
    }

    public String getReasoningDisplayText() {
        if (reasoningContent != null && !reasoningContent.isEmpty()) {
            return reasoningContent;
        }
        return reasoningFinished ? "本次没有返回详细思考摘要。" : "正在思考...";
    }

    public String getReasoningTitle() {
        if (!reasoningFinished) {
            return "正在思考...";
        }
        long seconds = Math.max(1, Math.round(reasoningDurationMs / 1000.0));
        return "已思考 " + seconds + " 秒";
    }
}
