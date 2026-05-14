package com.example.carchat.ui.sessionlist;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.ViewModel;

import com.example.carchat.domain.model.Session;
import com.example.carchat.domain.usecase.DeleteSessionUseCase;
import com.example.carchat.domain.usecase.GetSessionsUseCase;

import java.util.List;

import javax.inject.Inject;

import dagger.hilt.android.lifecycle.HiltViewModel;

@HiltViewModel
public class SessionListViewModel extends ViewModel {

    private final GetSessionsUseCase getSessionsUseCase;
    private final DeleteSessionUseCase deleteSessionUseCase;

    @Inject
    public SessionListViewModel(GetSessionsUseCase getSessionsUseCase,
                                DeleteSessionUseCase deleteSessionUseCase) {
        this.getSessionsUseCase = getSessionsUseCase;
        this.deleteSessionUseCase = deleteSessionUseCase;
    }

    public LiveData<List<Session>> getSessions() {
        return getSessionsUseCase.execute();
    }

    public void deleteSession(String sessionId) {
        deleteSessionUseCase.execute(sessionId);
    }
}
