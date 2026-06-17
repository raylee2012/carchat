package com.example.carchat.ui.sessionlist

import androidx.lifecycle.LiveData
import androidx.lifecycle.ViewModel
import com.example.carchat.domain.model.Session
import com.example.carchat.domain.usecase.DeleteSessionUseCase
import com.example.carchat.domain.usecase.GetSessionsUseCase
import dagger.hilt.android.lifecycle.HiltViewModel
import javax.inject.Inject

@HiltViewModel
class SessionListViewModel @Inject constructor(
    private val getSessionsUseCase: GetSessionsUseCase,
    private val deleteSessionUseCase: DeleteSessionUseCase,
) : ViewModel() {

    fun getSessions(): LiveData<List<Session>> = getSessionsUseCase.execute()

    fun deleteSession(sessionId: String) {
        deleteSessionUseCase.execute(sessionId)
    }
}
