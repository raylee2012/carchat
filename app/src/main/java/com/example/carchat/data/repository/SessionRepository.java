package com.example.carchat.data.repository;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.Transformations;

import android.os.Handler;
import android.os.Looper;

import com.example.carchat.data.local.dao.SessionDao;
import com.example.carchat.data.local.entity.SessionEntity;
import com.example.carchat.domain.model.Session;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class SessionRepository {
    private final SessionDao sessionDao;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    public SessionRepository(SessionDao sessionDao) {
        this.sessionDao = sessionDao;
    }

    public LiveData<List<Session>> getAllSessions() {
        return Transformations.map(sessionDao.getAllSessions(), entities -> {
            List<Session> sessions = new ArrayList<>();
            for (SessionEntity e : entities) {
                sessions.add(new Session(
                    e.getId(), e.getTitle(),
                    e.getCreatedAt(), e.getUpdatedAt()
                ));
            }
            return sessions;
        });
    }

    public void createSession(String title, SessionCallback callback) {
        executor.execute(() -> {
            SessionEntity entity = new SessionEntity(title);
            sessionDao.insertSession(entity);
            if (callback != null) {
                mainHandler.post(() -> callback.onCreated(entity.getId()));
            }
        });
    }

    public void deleteSession(String id) {
        executor.execute(() -> sessionDao.deleteSessionById(id));
    }

    public LiveData<Session> getLatestSession() {
        return Transformations.map(sessionDao.getLatestSession(), entity -> {
            if (entity == null) return null;
            return new Session(
                entity.getId(), entity.getTitle(),
                entity.getCreatedAt(), entity.getUpdatedAt()
            );
        });
    }

    public interface SessionCallback {
        void onCreated(String sessionId);
    }
}
