package com.example.carchat.domain.usecase

import com.example.carchat.data.repository.ChatRepository
import org.junit.Test
import org.mockito.Mockito.mock
import org.mockito.Mockito.verify

class SendMessageUseCaseImplTest {
    @Test
    fun execute_delegatesToRepository() {
        val repository = mock(ChatRepository::class.java)
        val useCase = SendMessageUseCaseImpl(repository)
        val callback = mock(SendMessageUseCase.SendCallback::class.java)

        useCase.execute("s-1", "r-1", "hello", "text", false, callback)

        verify(repository).sendMessage("s-1", "r-1", "hello", "text", false, callback)
    }
}
