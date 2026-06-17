package com.example.carchat.domain.usecase

import androidx.lifecycle.LiveData
import com.example.carchat.data.repository.SessionRepository
import com.example.carchat.domain.model.Session

class GetSessionsUseCaseImpl(
    private val repository: SessionRepository,
) : GetSessionsUseCase {
    override fun execute(): LiveData<List<Session>> = repository.getAllSessions()
}
