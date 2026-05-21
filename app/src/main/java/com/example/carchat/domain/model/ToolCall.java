package com.example.carchat.domain.model;

public class ToolCall {
    private String id;
    private String toolName;
    private String argumentsJson;
    private Status status;

    public enum Status { PENDING, EXECUTING, SUCCESS, ERROR, USER_REJECTED }

    public ToolCall(String id, String toolName, String argumentsJson) {
        this.id = id;
        this.toolName = toolName;
        this.argumentsJson = argumentsJson;
        this.status = Status.PENDING;
    }

    public String getId() { return id; }
    public String getToolName() { return toolName; }
    public String getArgumentsJson() { return argumentsJson; }
    public Status getStatus() { return status; }
    public void setStatus(Status status) { this.status = status; }
}
