package com.example.carchat.domain.usecase

import com.example.carchat.data.repository.ChatRepository

class SendMessageUseCaseImpl(
    private val repository: ChatRepository,
) : SendMessageUseCase {
    override fun execute(
        sessionId: String,
        previousResponseId: String?,
        text: String,
        contentType: String,
        webSearch: Boolean,
        callback: SendMessageUseCase.SendCallback,
    ) {
        repository.sendMessage(sessionId, previousResponseId, text, contentType, webSearch, callback)
    }
}
