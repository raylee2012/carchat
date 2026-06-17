package com.example.carchat.domain.usecase

import com.example.carchat.data.repository.SessionRepository

class DeleteSessionUseCaseImpl(
    private val repository: SessionRepository,
) : DeleteSessionUseCase {
    override fun execute(sessionId: String) {
        repository.deleteSession(sessionId)
    }
}
