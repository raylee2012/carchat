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
}
