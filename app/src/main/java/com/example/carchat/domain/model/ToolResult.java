package com.example.carchat.domain.model;

public class ToolResult {
    private String toolCallId;
    private String toolName;
    private Status status;
    private String content;

    public enum Status { SUCCESS, ERROR, USER_REJECTED }

    public ToolResult(String toolCallId, String toolName, Status status, String content) {
        this.toolCallId = toolCallId;
        this.toolName = toolName;
        this.status = status;
        this.content = content;
    }

    public String getToolCallId() { return toolCallId; }
    public String getToolName() { return toolName; }
    public Status getStatus() { return status; }
    public String getContent() { return content; }
}
