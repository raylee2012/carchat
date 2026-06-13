package com.example.carchat.domain.usecase;

import com.example.carchat.domain.model.Message;

public interface SendMessageUseCase {
    void execute(String sessionId, String previousResponseId, String text,
                 String contentType, boolean webSearch, SendCallback callback);

    interface SendCallback {
        void onStreamContent(String delta);
        void onComplete(Message fullMessage);
        void onError(String error);
        default void onReasoningContent(String delta) {}
    }
}
