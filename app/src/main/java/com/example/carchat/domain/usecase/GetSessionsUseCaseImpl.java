package com.example.carchat.domain.usecase;

import androidx.lifecycle.LiveData;
import com.example.carchat.data.repository.SessionRepository;
import com.example.carchat.domain.model.Session;

import java.util.List;

public class GetSessionsUseCaseImpl implements GetSessionsUseCase {
    private final SessionRepository repository;

    public GetSessionsUseCaseImpl(SessionRepository repository) {
        this.repository = repository;
    }

    @Override
    public LiveData<List<Session>> execute() {
        return repository.getAllSessions();
    }
}
