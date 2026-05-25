package com.example.carchat.data.local.dao;

import androidx.lifecycle.LiveData;
import androidx.room.*;
import com.example.carchat.data.local.entity.MessageEntity;
import java.util.List;

@Dao
public interface MessageDao {
    @Query("SELECT * FROM messages WHERE sessionId = :sessionId ORDER BY createdAt ASC")
    LiveData<List<MessageEntity>> getMessagesBySessionId(String sessionId);

    @Query("SELECT id, sessionId, role, contentType, " +
        "substr(content, 1, 200000) AS content, fileUrl, createdAt, " +
        "tool_call_id, tool_calls_json, mode, original_user_text " +
        "FROM messages WHERE sessionId = :sessionId ORDER BY createdAt ASC")
    List<MessageEntity> getMessagesBySessionIdSync(String sessionId);

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insertMessage(MessageEntity message);

    @Query("DELETE FROM messages WHERE sessionId = :sessionId")
    void deleteMessagesBySessionId(String sessionId);

    @Query("SELECT COUNT(*) FROM messages WHERE sessionId = :sessionId")
    LiveData<Integer> getMessageCount(String sessionId);

    @Query("SELECT id, sessionId, role, contentType, " +
        "substr(content, 1, 200000) AS content, fileUrl, createdAt, " +
        "tool_call_id, tool_calls_json, mode, original_user_text " +
        "FROM messages WHERE sessionId = :sessionId ORDER BY createdAt DESC LIMIT :limit OFFSET :offset")
    List<MessageEntity> getMessagesBySessionIdPaged(String sessionId, int limit, int offset);

    @Query("SELECT COUNT(*) FROM messages WHERE sessionId = :sessionId")
    int getMessageCountSync(String sessionId);

    @Query("SELECT * FROM messages WHERE id = :id LIMIT 1")
    LiveData<MessageEntity> getMessageById(String id);

    @Query("SELECT id, sessionId, role, contentType, content, fileUrl, createdAt, " +
        "tool_call_id, tool_calls_json, mode, original_user_text " +
        "FROM messages WHERE id = :id LIMIT 1")
    MessageEntity getMessageByIdSync(String id);
}
