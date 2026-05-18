package com.example.carchat.ui.chat;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import com.example.carchat.domain.model.Message;
import com.example.carchat.domain.model.Session;
import com.example.carchat.data.repository.ChatRepository;
import com.example.carchat.domain.usecase.DeleteSessionUseCase;
import com.example.carchat.domain.usecase.GetSessionsUseCase;
import com.example.carchat.domain.usecase.SendMessageUseCase;

import java.util.ArrayList;
import java.util.List;

import javax.inject.Inject;

import dagger.hilt.android.lifecycle.HiltViewModel;

@HiltViewModel
public class ChatViewModel extends ViewModel {

    private final SendMessageUseCase sendMessageUseCase;
    private final GetSessionsUseCase getSessionsUseCase;
    private final DeleteSessionUseCase deleteSessionUseCase;
    private final ChatRepository chatRepository;

    private final MutableLiveData<List<Message>> messages = new MutableLiveData<>(new ArrayList<>());
    private final MutableLiveData<Boolean> isLoading = new MutableLiveData<>(false);
    private final MutableLiveData<String> error = new MutableLiveData<>(null);
    private final MutableLiveData<String> currentSessionId = new MutableLiveData<>(null);
    private final MutableLiveData<String> currentSessionTitle = new MutableLiveData<>(null);
    private final MutableLiveData<Boolean> loadingMore = new MutableLiveData<>(false);

    private boolean webSearchEnabled = false;
    private String lastSentText = null;
    private int currentPage = 0;
    private static final int PAGE_SIZE = 20;
    private boolean hasMoreMessages = false;
    private boolean isLoadingMore = false;

    @Inject
    public ChatViewModel(SendMessageUseCase sendMessageUseCase,
                         GetSessionsUseCase getSessionsUseCase,
                         DeleteSessionUseCase deleteSessionUseCase,
                         ChatRepository chatRepository) {
        this.sendMessageUseCase = sendMessageUseCase;
        this.getSessionsUseCase = getSessionsUseCase;
        this.deleteSessionUseCase = deleteSessionUseCase;
        this.chatRepository = chatRepository;
    }

    public LiveData<List<Message>> getMessages() {
        return messages;
    }

    public LiveData<Boolean> getIsLoading() {
        return isLoading;
    }

    public LiveData<String> getError() {
        return error;
    }

    public LiveData<String> getCurrentSessionId() {
        return currentSessionId;
    }

    public LiveData<String> getCurrentSessionTitle() {
        return currentSessionTitle;
    }

    public LiveData<Boolean> getLoadingMore() {
        return loadingMore;
    }

    public boolean isWebSearchEnabled() {
        return webSearchEnabled;
    }

    public void setWebSearchEnabled(boolean enabled) {
        this.webSearchEnabled = enabled;
    }

    public LiveData<List<Session>> getAllSessions() {
        return getSessionsUseCase.execute();
    }

    public void setCurrentSession(String sessionId) {
        setCurrentSession(sessionId, null);
    }

    public void setCurrentSession(String sessionId, String title) {
        currentSessionId.setValue(sessionId);
        currentSessionTitle.setValue(title);
        messages.setValue(new ArrayList<>());
        currentPage = 0;
        hasMoreMessages = false;
        isLoadingMore = false;
        loadMessagesInternal(0);
    }

    private void loadMessagesInternal(int page) {
        String sid = currentSessionId.getValue();
        if (sid == null) return;
        chatRepository.loadMessages(sid, page, PAGE_SIZE,
            (list, hasMore) -> {
                this.hasMoreMessages = hasMore;
                if (page == 0) {
                    messages.setValue(list);
                } else {
                    List<Message> current = messages.getValue();
                    if (current == null) current = new ArrayList<>();
                    current.addAll(0, list);
                    messages.setValue(current);
                }
            });
    }

    public void loadMoreMessages() {
        if (isLoadingMore || !hasMoreMessages) return;
        isLoadingMore = true;
        loadingMore.setValue(true);
        currentPage++;
        String sid = currentSessionId.getValue();
        if (sid == null) {
            isLoadingMore = false;
            loadingMore.setValue(false);
            return;
        }
        chatRepository.loadMessages(sid, currentPage, PAGE_SIZE,
            (list, hasMore) -> {
                this.hasMoreMessages = hasMore;
                List<Message> current = messages.getValue();
                if (current == null) current = new ArrayList<>();
                current.addAll(0, list);
                messages.setValue(current);
                isLoadingMore = false;
                loadingMore.setValue(false);
            });
    }

    public void deleteSession(String sessionId) {
        deleteSessionUseCase.execute(sessionId);
    }

    public void sendText(String text) {
        sendMessage(text, "text");
    }

    public void sendImage(String dataUrl) {
        sendMessage(dataUrl, "image");
    }

    private void sendMessage(String content, String contentType) {
        String sid = currentSessionId.getValue();
        if (sid == null || content == null || content.trim().isEmpty()) return;
        if (Boolean.TRUE.equals(isLoading.getValue())) return;

        String trimmed = content.trim();
        lastSentText = trimmed;
        isLoading.setValue(true);
        error.setValue(null);

        // Add user message to local list
        List<Message> current = new ArrayList<>(messages.getValue());
        Message userMsg = new Message(
            java.util.UUID.randomUUID().toString(),
            sid, "user", contentType, trimmed, null,
            System.currentTimeMillis()
        );
        current.add(userMsg);

        // Add typing indicator placeholder
        Message typingMsg = new Message(
            java.util.UUID.randomUUID().toString(),
            sid, "assistant", "typing", "", null,
            System.currentTimeMillis()
        );
        typingMsg.setStreaming(true);
        current.add(typingMsg);

        messages.setValue(current);

        sendMessageUseCase.execute(sid, trimmed, contentType, webSearchEnabled,
            new SendMessageUseCase.SendCallback() {
                @Override
                public void onStreamContent(String delta) {
                    List<Message> currentList = messages.getValue();
                    if (currentList == null) return;

                    List<Message> updated = new ArrayList<>(currentList);
                    // Remove typing indicator if present
                    boolean hadTyping = false;
                    for (int i = updated.size() - 1; i >= 0; i--) {
                        if ("typing".equals(updated.get(i).getContentType())) {
                            updated.remove(i);
                            hadTyping = true;
                        }
                    }

                    Message last = updated.isEmpty() ? null : updated.get(updated.size() - 1);
                    if (last == null || !("assistant".equals(last.getRole()) && last.isStreaming())) {
                        Message placeholder = new Message(
                            java.util.UUID.randomUUID().toString(),
                            sid, "assistant", "text", delta, null,
                            System.currentTimeMillis());
                        placeholder.setStreaming(true);
                        updated.add(placeholder);
                        messages.setValue(updated);
                    } else {
                        last.setContent(last.getContent() + delta);
                        if (hadTyping) {
                            messages.setValue(updated);
                        } else {
                            messages.setValue(new ArrayList<>(updated));
                        }
                    }
                }

                @Override
                public void onComplete(Message fullMessage) {
                    removeTypingIndicator(); // 确保 typing 已移除
                    List<Message> currentList = new ArrayList<>(messages.getValue());
                    // Replace the last streaming assistant message
                    for (int i = currentList.size() - 1; i >= 0; i--) {
                        Message msg = currentList.get(i);
                        if ("assistant".equals(msg.getRole()) && msg.isStreaming()) {
                            currentList.set(i, fullMessage);
                            messages.setValue(currentList);
                            isLoading.setValue(false);
                            return;
                        }
                    }
                    currentList.add(fullMessage);
                    messages.setValue(currentList);
                    isLoading.setValue(false);
                }

                @Override
                public void onError(String err) {
                    removeTypingIndicator(); // 确保 typing 已移除
                    List<Message> currentList = new ArrayList<>(messages.getValue());
                    for (int i = currentList.size() - 1; i >= 0; i--) {
                        Message msg = currentList.get(i);
                        if ("assistant".equals(msg.getRole()) && msg.isStreaming()) {
                            msg.setError(true);
                            msg.setStreaming(false);
                            msg.setContent("[Error: " + err + "]");
                            break;
                        }
                    }
                    messages.setValue(currentList);
                    error.setValue(err);
                    isLoading.setValue(false);
                }
            });
    }

    public void clearError() {
        error.setValue(null);
    }

    private void removeTypingIndicator() {
        List<Message> currentList = messages.getValue();
        if (currentList == null) return;
        List<Message> updated = new ArrayList<>(currentList);
        boolean removed = false;
        for (int i = updated.size() - 1; i >= 0; i--) {
            if ("typing".equals(updated.get(i).getContentType())) {
                updated.remove(i);
                removed = true;
            }
        }
        if (removed) {
            messages.setValue(updated);
        }
    }

    public void retryLastMessage() {
        if (lastSentText != null) {
            sendText(lastSentText);
        }
    }
}
