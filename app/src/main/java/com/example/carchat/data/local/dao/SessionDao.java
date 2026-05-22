package com.example.carchat.data.local.dao;

import androidx.lifecycle.LiveData;
import androidx.room.*;
import com.example.carchat.data.local.entity.SessionEntity;
import java.util.List;

@Dao
public interface SessionDao {
    @Query("SELECT * FROM sessions ORDER BY updatedAt DESC")
    LiveData<List<SessionEntity>> getAllSessions();

    @Query("SELECT * FROM sessions WHERE id = :id LIMIT 1")
    LiveData<SessionEntity> getSessionById(String id);

    @Query("SELECT * FROM sessions WHERE id = :id LIMIT 1")
    SessionEntity getSessionByIdSync(String id);

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insertSession(SessionEntity session);

    @Update
    void updateSession(SessionEntity session);

    @Query("UPDATE sessions SET title = :title, updatedAt = :updatedAt WHERE id = :id")
    void updateSessionTitleDirect(String id, String title, long updatedAt);

    @Delete
    void deleteSession(SessionEntity session);

    @Query("DELETE FROM sessions WHERE id = :id")
    void deleteSessionById(String id);

    @Query("SELECT * FROM sessions ORDER BY updatedAt DESC LIMIT 1")
    LiveData<SessionEntity> getLatestSession();
}
