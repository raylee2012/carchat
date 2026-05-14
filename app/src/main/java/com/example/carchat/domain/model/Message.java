package com.example.carchat.domain.model;

public class Message {
    private String id;
    private String sessionId;
    private String role;         // "user" | "assistant"
    private String contentType;  // "text" | "image" | "pdf" | "txt"
    private String content;
    private String fileUrl;
    private long createdAt;
    private boolean isError;
    private boolean isStreaming;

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
}
