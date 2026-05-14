package com.example.carchat.domain.usecase;

import com.example.carchat.data.repository.SessionRepository;

public class DeleteSessionUseCaseImpl implements DeleteSessionUseCase {
    private final SessionRepository repository;

    public DeleteSessionUseCaseImpl(SessionRepository repository) {
        this.repository = repository;
    }

    @Override
    public void execute(String sessionId) {
        repository.deleteSession(sessionId);
    }
}
