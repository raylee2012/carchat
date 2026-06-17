package com.example.carchat.domain.usecase

import com.example.carchat.domain.model.Message

interface SendMessageUseCase {
    fun execute(
        sessionId: String,
        previousResponseId: String?,
        text: String,
        contentType: String,
        webSearch: Boolean,
        callback: SendCallback,
    )

    abstract class SendCallback {
        abstract fun onStreamContent(delta: String)
        abstract fun onComplete(fullMessage: Message)
        abstract fun onError(error: String)
        open fun onReasoningContent(delta: String) {}
    }
}
