package com.example.carchat.data.repository

import android.os.Handler
import android.os.Looper
import androidx.lifecycle.LiveData
import androidx.lifecycle.MediatorLiveData
import com.example.carchat.data.local.dao.SessionDao
import com.example.carchat.data.local.entity.SessionEntity
import com.example.carchat.domain.model.Session
import java.util.concurrent.Executors

open class SessionRepository(
    private val sessionDao: SessionDao,
) {
    private val executor = Executors.newSingleThreadExecutor()
    private val mainHandler = Handler(Looper.getMainLooper())

    open fun getAllSessions(): LiveData<List<Session>> =
        MediatorLiveData<List<Session>>().apply {
            val source = sessionDao.getAllSessions()
            addSource(source) { entities ->
                value = entities.map { entity ->
                    Session(entity.id, entity.title, entity.createdAt, entity.updatedAt)
                }
            }
        }

    open fun createSession(title: String, callback: SessionCallback?) {
        executor.execute {
            val entity = SessionEntity(title)
            sessionDao.insertSession(entity)
            callback?.let { cb ->
                mainHandler.post { cb.onCreated(entity.id) }
            }
        }
    }

    open fun deleteSession(id: String) {
        executor.execute { sessionDao.deleteSessionById(id) }
    }

    open fun getLatestSession(): LiveData<Session> =
        MediatorLiveData<Session>().apply {
            val source = sessionDao.getLatestSession()
            addSource(source) { entity ->
                value = entity?.let { Session(it.id, it.title, it.createdAt, it.updatedAt) }
            }
        }

    fun interface SessionCallback {
        fun onCreated(sessionId: String)
    }
}
