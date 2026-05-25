package com.example.carchat.data.local.entity;

import androidx.annotation.NonNull;
import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.Ignore;
import androidx.room.PrimaryKey;
import java.util.UUID;

@Entity(tableName = "sessions")
public class SessionEntity {
    @PrimaryKey @NonNull
    private String id;
    private String title;
    private long createdAt;
    private long updatedAt;
    @ColumnInfo(name = "last_response_id")
    private String lastResponseId;

    @Ignore
    public SessionEntity() {
        this.id = UUID.randomUUID().toString();
    }

    public SessionEntity(String title) {
        this.id = UUID.randomUUID().toString();
        this.title = title;
        this.createdAt = System.currentTimeMillis();
        this.updatedAt = this.createdAt;
    }

    @NonNull
    public String getId() { return id; }
    public void setId(@NonNull String id) { this.id = id; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public long getCreatedAt() { return createdAt; }
    public void setCreatedAt(long createdAt) { this.createdAt = createdAt; }
    public long getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(long updatedAt) { this.updatedAt = updatedAt; }
    public String getLastResponseId() { return lastResponseId; }
    public void setLastResponseId(String lastResponseId) { this.lastResponseId = lastResponseId; }
}
