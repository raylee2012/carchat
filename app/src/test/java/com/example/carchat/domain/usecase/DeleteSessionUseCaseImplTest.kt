package com.example.carchat.domain.usecase

import com.example.carchat.data.repository.SessionRepository
import org.junit.Test
import org.mockito.Mockito.mock
import org.mockito.Mockito.verify

class DeleteSessionUseCaseImplTest {
    @Test
    fun execute_delegatesToRepository() {
        val repository = mock(SessionRepository::class.java)
        val useCase = DeleteSessionUseCaseImpl(repository)

        useCase.execute("s-1")

        verify(repository).deleteSession("s-1")
    }
}
