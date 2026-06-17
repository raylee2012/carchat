package com.example.carchat.domain.usecase

import androidx.lifecycle.LiveData
import com.example.carchat.domain.model.Session

interface GetSessionsUseCase {
    fun execute(): LiveData<List<Session>>
}
