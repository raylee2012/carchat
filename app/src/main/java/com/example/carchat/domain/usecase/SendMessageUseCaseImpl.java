package com.example.carchat.domain.usecase;

import com.example.carchat.data.repository.ChatRepository;

public class SendMessageUseCaseImpl implements SendMessageUseCase {
    private final ChatRepository repository;

    public SendMessageUseCaseImpl(ChatRepository repository) {
        this.repository = repository;
    }

    @Override
    public void execute(String sessionId, String previousResponseId, String text,
                        String contentType, boolean webSearch, SendCallback callback) {
        repository.sendMessage(sessionId, previousResponseId, text, contentType, webSearch, callback);
    }
}
