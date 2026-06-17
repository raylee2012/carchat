package com.example.carchat.domain.usecase

import androidx.lifecycle.MutableLiveData
import com.example.carchat.data.repository.SessionRepository
import com.example.carchat.domain.model.Session
import org.junit.Assert.assertSame
import org.junit.Test
import org.mockito.Mockito.`when`
import org.mockito.Mockito.mock

class GetSessionsUseCaseImplTest {
    @Test
    fun execute_returnsRepositoryLiveData() {
        val repository = mock(SessionRepository::class.java)
        val liveData = MutableLiveData<List<Session>>()
        `when`(repository.getAllSessions()).thenReturn(liveData)

        val useCase = GetSessionsUseCaseImpl(repository)

        assertSame(liveData, useCase.execute())
    }
}
