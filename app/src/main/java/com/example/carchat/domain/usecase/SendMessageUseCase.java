package com.example.carchat.domain.usecase;

import com.example.carchat.domain.model.Message;

public interface SendMessageUseCase {
    void execute(String sessionId, String text, boolean webSearch,
                 SendCallback callback);

    interface SendCallback {
        void onStreamContent(String delta);
        void onComplete(Message fullMessage);
        void onError(String error);
    }
}
