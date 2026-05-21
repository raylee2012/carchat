package com.example.carchat.domain.model;

public class ToolCallDecision {
    private String toolCallId;
    private Decision decision;

    public enum Decision { APPROVED, REJECTED }

    public ToolCallDecision(String toolCallId, Decision decision) {
        this.toolCallId = toolCallId;
        this.decision = decision;
    }

    public String getToolCallId() { return toolCallId; }
    public Decision getDecision() { return decision; }
}
