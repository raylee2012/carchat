package com.example.carchat.data.local.entity;

import androidx.annotation.NonNull;
import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.ForeignKey;
import androidx.room.Ignore;
import androidx.room.Index;
import androidx.room.PrimaryKey;
import java.util.UUID;

@Entity(
    tableName = "messages",
    foreignKeys = @ForeignKey(
        entity = SessionEntity.class,
        parentColumns = "id",
        childColumns = "sessionId",
        onDelete = ForeignKey.CASCADE
    ),
    indices = @Index("sessionId")
)
public class MessageEntity {
    @PrimaryKey @NonNull
    private String id;
    private String sessionId;
    private String role;         // "user" | "assistant" | "system"
    private String contentType;  // "text" | "image" | "pdf" | "txt" | "video_search" | "navi_confirm"
    private String content;
    private String fileUrl;
    private long createdAt;
    @ColumnInfo(name = "tool_call_id")
    private String toolCallId;
    @ColumnInfo(name = "tool_calls_json")
    private String toolCallsJson;
    @ColumnInfo(name = "mode")
    private String mode;
    @ColumnInfo(name = "original_user_text")
    private String originalUserText;

    @Ignore
    public MessageEntity() {
        this.id = UUID.randomUUID().toString();
    }

    public MessageEntity(String sessionId, String role, String contentType,
                         String content, String fileUrl) {
        this.id = UUID.randomUUID().toString();
        this.sessionId = sessionId;
        this.role = role;
        this.contentType = contentType;
        this.content = content;
        this.fileUrl = fileUrl;
        this.createdAt = System.currentTimeMillis();
    }

    @NonNull public String getId() { return id; }
    public void setId(@NonNull String id) { this.id = id; }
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
    public String getToolCallId() { return toolCallId; }
    public void setToolCallId(String toolCallId) { this.toolCallId = toolCallId; }
    public String getToolCallsJson() { return toolCallsJson; }
    public void setToolCallsJson(String toolCallsJson) { this.toolCallsJson = toolCallsJson; }
    public String getMode() { return mode; }
    public void setMode(String mode) { this.mode = mode; }
    public String getOriginalUserText() { return originalUserText; }
    public void setOriginalUserText(String originalUserText) { this.originalUserText = originalUserText; }
}
