package com.example.carchat.ui.chat;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

import android.content.Context;

import com.example.carchat.data.local.ApiKeyManager;
import com.example.carchat.domain.model.Message;
import com.example.carchat.domain.model.Session;
import com.example.carchat.domain.model.ToolCall;
import com.example.carchat.domain.model.ToolCallDecision;
import com.example.carchat.data.repository.ChatRepository;
import com.example.carchat.domain.usecase.DeleteSessionUseCase;
import com.example.carchat.domain.usecase.FunctionCallUseCase;
import com.example.carchat.domain.usecase.GetSessionsUseCase;
import com.example.carchat.domain.usecase.SendMessageUseCase;
import com.example.carchat.domain.model.VehicleState;
import com.example.carchat.ui.common.VideoSearchHelper;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Consumer;

import javax.inject.Inject;

import dagger.hilt.android.qualifiers.ApplicationContext;
import dagger.hilt.android.lifecycle.HiltViewModel;

@HiltViewModel
public class ChatViewModel extends ViewModel {

    private final SendMessageUseCase sendMessageUseCase;
    private final FunctionCallUseCase functionCallUseCase;
    private final GetSessionsUseCase getSessionsUseCase;
    private final DeleteSessionUseCase deleteSessionUseCase;
    private final ChatRepository chatRepository;
    private final Context appContext;

    private final MutableLiveData<List<Message>> messages = new MutableLiveData<>(new ArrayList<>());
    private final MutableLiveData<Boolean> isLoading = new MutableLiveData<>(false);
    private final MutableLiveData<String> error = new MutableLiveData<>(null);
    private final MutableLiveData<String> currentSessionId = new MutableLiveData<>(null);
    private final MutableLiveData<String> currentSessionTitle = new MutableLiveData<>(null);
    private final MutableLiveData<Boolean> loadingMore = new MutableLiveData<>(false);

    private final MutableLiveData<String> mLastAssistantText = new MutableLiveData<>(null);

    private boolean webSearchEnabled = false;
    private String lastSentText = null;
    private int currentPage = 0;
    private static final int PAGE_SIZE = 20;
    private boolean hasMoreMessages = false;
    private boolean isLoadingMore = false;
    private final Map<String, String> sessionLastResponseIds = new HashMap<>();
    private final VehicleState vehicleState;
    private Message pendingReasoning;

    @Inject
    public ChatViewModel(SendMessageUseCase sendMessageUseCase,
                         FunctionCallUseCase functionCallUseCase,
                         GetSessionsUseCase getSessionsUseCase,
                         DeleteSessionUseCase deleteSessionUseCase,
                         ChatRepository chatRepository,
                         @ApplicationContext Context appContext,
                         VehicleState vehicleState) {
        this.sendMessageUseCase = sendMessageUseCase;
        this.functionCallUseCase = functionCallUseCase;
        this.getSessionsUseCase = getSessionsUseCase;
        this.deleteSessionUseCase = deleteSessionUseCase;
        this.chatRepository = chatRepository;
        this.appContext = appContext;
        this.vehicleState = vehicleState;
    }

    ChatViewModel(SendMessageUseCase sendMessageUseCase,
                  FunctionCallUseCase functionCallUseCase,
                  GetSessionsUseCase getSessionsUseCase,
                  DeleteSessionUseCase deleteSessionUseCase,
                  ChatRepository chatRepository,
                  VehicleState vehicleState) {
        this(sendMessageUseCase, functionCallUseCase, getSessionsUseCase,
            deleteSessionUseCase, chatRepository, null, vehicleState);
    }

    public LiveData<List<Message>> getMessages() {
        return messages;
    }

    public void addVideoSearchMessage(String userText, String keyword) {
        String sid = currentSessionId.getValue();
        if (sid == null || userText == null || userText.trim().isEmpty()) return;
        if (Boolean.TRUE.equals(isLoading.getValue())) return;

        List<Message> current = new ArrayList<>(messages.getValue());
        String trimmed = userText.trim();
        long userCreatedAt = System.currentTimeMillis();
        Message userMsg = new Message(
            java.util.UUID.randomUUID().toString(),
            sid, "user", "text", trimmed, null,
            userCreatedAt
        );
        current.add(userMsg);
        chatRepository.saveMessageSync(userMsg);

        // 插入文本回复 + 触发TTS
        Message textReply = new Message(
            java.util.UUID.randomUUID().toString(),
            sid, "assistant", "text", "已为您找到以下视频结果", null,
            userCreatedAt + 1
        );
        current.add(textReply);
        chatRepository.saveMessageSync(textReply);
        mLastAssistantText.setValue("已为您找到以下视频结果");

        Message videoCard = new Message(
            java.util.UUID.randomUUID().toString(),
            sid, "assistant", "video_search", keyword, null,
            userCreatedAt + 2
        );
        current.add(videoCard);
        chatRepository.saveMessageSync(videoCard);
        messages.setValue(current);
    }

    private void injectNaviConfirmIfNeeded(String sid, long afterCreatedAt, int beforeNavigationVersion) {
        if (!shouldInjectNaviConfirm(beforeNavigationVersion)) return;
        String dest = vehicleState.getDestination();
        String dist = vehicleState.getDistance();
        String eta = vehicleState.getEta();
        if (dest == null || dest.isEmpty()) return;

        List<Message> currentList = new ArrayList<>(messages.getValue());
        for (int i = currentList.size() - 1; i >= 0; i--) {
            if ("navi_confirm".equals(currentList.get(i).getContentType())) {
                currentList.remove(i);
            }
        }
        String content = (dest != null ? dest : "") + "|"
            + (dist != null ? dist : "") + "|"
            + (eta != null ? eta : "") + "|"
            + vehicleState.getLatitude() + "|"
            + vehicleState.getLongitude() + "|"
            + vehicleState.getBattery() + "|"
            + vehicleState.getRange();
        Message card = new Message(
            java.util.UUID.randomUUID().toString(),
            sid, "assistant", "navi_confirm", content, null,
            Math.max(System.currentTimeMillis(), afterCreatedAt + 1)
        );
        currentList.add(card);
        chatRepository.saveMessageSync(card);
        messages.setValue(currentList);
    }

    boolean shouldInjectNaviConfirm(int beforeNavigationVersion) {
        return vehicleState.hasNavi()
            && vehicleState.hasCoordinates()
            && vehicleState.getNavigationChangeVersion() > beforeNavigationVersion;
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

    public MutableLiveData<String> getLastAssistantText() {
        return mLastAssistantText;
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
        chatRepository.getSessionLastResponseId(sessionId, lastId -> {
            if (lastId != null) {
                sessionLastResponseIds.put(sessionId, lastId);
            }
        });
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
        String keyword = VideoSearchHelper.extractVideoSearchKeyword(text);
        if (keyword != null) {
            addVideoSearchMessage(text, keyword);
            return;
        }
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
        clearPendingReasoning();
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
        chatRepository.saveMessageSync(userMsg);
        chatRepository.updateSessionTitle(sid, trimmed);

        // Add typing indicator placeholder
        boolean showReasoning = isReasoningDisplayEnabled();
        Message typingMsg = new Message(
            java.util.UUID.randomUUID().toString(),
            sid, "assistant", showReasoning ? "text" : "typing", "", null,
            System.currentTimeMillis()
        );
        typingMsg.setStreaming(true);
        if (showReasoning) {
            typingMsg.startReasoning(System.currentTimeMillis());
        }
        current.add(typingMsg);

        messages.setValue(current);

        String prevRespId = sessionLastResponseIds.get(sid);
        int beforeNavigationVersion = vehicleState.getNavigationChangeVersion();
        functionCallUseCase.execute(sid, prevRespId, trimmed, contentType, webSearchEnabled,
            new FunctionCallUseCase.FunctionCallCallback() {
                @Override
                public void onToolPlan(List<ToolCall> plan, Consumer<List<ToolCallDecision>> onDecision) {
                    cancelPendingStreamContent();
                    String sid = currentSessionId.getValue();
                    if (sid == null) return;
                    Message planMsg = new Message(
                        java.util.UUID.randomUUID().toString(),
                        sid, "assistant", "tool_plan", "", null,
                        System.currentTimeMillis()
                    );
                    planMsg.setToolCalls(plan);
                    Consumer<List<ToolCallDecision>> wrappedDecision = decisions -> {
                        planMsg.setDecisionConsumer(null);
                        onDecision.accept(decisions);
                    };
                    planMsg.setDecisionConsumer(wrappedDecision);
                    List<Message> currentList = new ArrayList<>(messages.getValue());
                    currentList.add(planMsg);
                    messages.setValue(currentList);
                }

                @Override
                public void onReasoningContent(String delta) {
                    handleReasoningContent(delta);
                }

                @Override
                public void onStreamContent(String delta) {
                    handleStreamContent(delta, sid);
                }

                @Override
                public void onComplete(Message fullMessage) {
                    if (fullMessage == null) {
                        error.setValue("Empty response");
                        isLoading.setValue(false);
                        return;
                    }
                    List<Message> currentList = new ArrayList<>(messages.getValue());
                    boolean replaced = false;
                    for (int i = currentList.size() - 1; i >= 0; i--) {
                        Message msg = currentList.get(i);
                        if ("assistant".equals(msg.getRole()) && msg.isStreaming()) {
                            copyAndFinishReasoning(msg, fullMessage);
                            fullMessage.setStreaming(false);
                            currentList.set(i, fullMessage);
                            replaced = true;
                            break;
                        }
                    }
                    for (int i = currentList.size() - 1; i >= 0; i--) {
                        Message msg = currentList.get(i);
                        if ("assistant".equals(msg.getRole())
                                && ("typing".equals(msg.getContentType()) || msg.isStreaming())) {
                            currentList.remove(i);
                        }
                    }
                    for (int i = currentList.size() - 1; i >= 0; i--) {
                        Message msg = currentList.get(i);
                        if ("tool_plan".equals(msg.getContentType())) {
                            msg.setDecisionConsumer(null);
                            break;
                        }
                    }
                    if (!replaced && fullMessage.getContent() != null && !fullMessage.getContent().isEmpty()) {
                        copyAndFinishReasoning(null, fullMessage);
                        fullMessage.setStreaming(false);
                        currentList.add(fullMessage);
                    }
                    messages.setValue(currentList);
                    isLoading.setValue(false);
                    if (replaced) {
                        mLastAssistantText.setValue(fullMessage.getContent());
                    }
                    chatRepository.saveMessageSync(fullMessage);
                    injectNaviConfirmIfNeeded(sid, fullMessage.getCreatedAt(), beforeNavigationVersion);
                }

                @Override
                public void onError(String err) {
                    cancelPendingStreamContent();
                    clearPendingReasoning();
                    List<Message> currentList = new ArrayList<>(messages.getValue());
                    boolean found = false;
                    for (int i = currentList.size() - 1; i >= 0; i--) {
                        Message msg = currentList.get(i);
                        if ("assistant".equals(msg.getRole()) && msg.isStreaming()) {
                            msg.setError(true);
                            msg.setStreaming(false);
                            msg.clearReasoning();
                            msg.setContent("[Error: " + err + "]");
                            found = true;
                            break;
                        }
                    }
                    if (!found) {
                        for (int i = currentList.size() - 1; i >= 0; i--) {
                            Message msg = currentList.get(i);
                            if ("tool_plan".equals(msg.getContentType())) {
                                msg.setError(true);
                                msg.setContent("[Error: " + err + "]");
                                msg.setDecisionConsumer(null);
                                found = true;
                                break;
                            }
                        }
                    }
                    if (!found) {
                        Message errMsg = new Message(
                            java.util.UUID.randomUUID().toString(),
                            currentSessionId.getValue(),
                            "assistant", "text",
                            "[Error: " + err + "]", null,
                            System.currentTimeMillis()
                        );
                        errMsg.setError(true);
                        currentList.add(errMsg);
                    }
                    messages.setValue(currentList);
                    error.setValue(err);
                    isLoading.setValue(false);
                }

                @Override
                public void onToolExecutionStarted() {
                    // Keep existing streaming content visible, no need to add another typing indicator.
                    // handleStreamContent() will append new deltas to the existing placeholder.
                }

                @Override
                public void onResponseId(String responseId) {
                    String sid = currentSessionId.getValue();
                    if (sid != null && responseId != null) {
                        sessionLastResponseIds.put(sid, responseId);
                        chatRepository.saveSessionLastResponseId(sid, responseId);
                    }
                }

                @Override
                public void onVideoSearch(String keyword) {
                    /* 视频搜索标记触发：删除当前 streaming 消息，插入视频搜索卡片 */
                    String sid = currentSessionId.getValue();
                    if (sid == null) return;
                    List<Message> currentList = new ArrayList<>(messages.getValue());
                    Message reasoningSource = null;
                    for (int i = currentList.size() - 1; i >= 0; i--) {
                        Message msg = currentList.get(i);
                        if ("typing".equals(msg.getContentType()) || msg.isStreaming()) {
                            if (reasoningSource == null && msg.isReasoningEnabled()) {
                                reasoningSource = msg;
                            }
                            currentList.remove(i);
                        }
                    }
                    /* 插入文本回复 */
                    Message textReply = new Message(
                        java.util.UUID.randomUUID().toString(),
                        sid, "assistant", "text", "已为您找到以下视频结果", null,
                        System.currentTimeMillis()
                    );
                    copyAndFinishReasoning(reasoningSource, textReply);
                    currentList.add(textReply);
                    mLastAssistantText.setValue("已为您找到以下视频结果");

                    /* 插入视频搜索卡片消息 */
                    Message card = new Message(
                        java.util.UUID.randomUUID().toString(),
                        sid, "assistant", "video_search", keyword, null,
                        System.currentTimeMillis()
                    );
                    currentList.add(card);
                    messages.setValue(currentList);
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

    private void handleStreamContent(String delta, String sid) {
        List<Message> currentList = messages.getValue();
        if (currentList == null) return;

        List<Message> updated = new ArrayList<>(currentList);
        Message streamingTarget = null;
        // Replace the last typing indicator with text placeholder in-place to avoid
        // RecyclerView remove+insert animations causing a visual gap.
        boolean replacedTyping = false;
        for (int i = updated.size() - 1; i >= 0; i--) {
            if ("typing".equals(updated.get(i).getContentType())) {
                updated.get(i).setContentType("text");
                updated.get(i).setContent(delta == null ? "" : delta);
                streamingTarget = updated.get(i);
                replacedTyping = true;
                break;
            }
        }

        if (!replacedTyping) {
            Message last = updated.isEmpty() ? null : updated.get(updated.size() - 1);
            if (last != null && "assistant".equals(last.getRole()) && last.isStreaming()) {
                String currentContent = last.getContent() == null ? "" : last.getContent();
                String safeDelta = delta == null ? "" : delta;
                last.setContent(currentContent + safeDelta);
                streamingTarget = last;
            } else {
                Message placeholder = new Message(
                    java.util.UUID.randomUUID().toString(),
                    sid, "assistant", "text", delta == null ? "" : delta, null,
                    System.currentTimeMillis());
                placeholder.setStreaming(true);
                if (isReasoningDisplayEnabled()) {
                    placeholder.startReasoning(System.currentTimeMillis());
                }
                updated.add(placeholder);
                streamingTarget = placeholder;
            }
        }
        applyPendingReasoningToStreaming(streamingTarget);
        messages.setValue(updated);
    }

    private void handleReasoningContent(String delta) {
        List<Message> currentList = messages.getValue();
        if (currentList == null) return;

        List<Message> updated = new ArrayList<>(currentList);
        for (int i = updated.size() - 1; i >= 0; i--) {
            Message msg = updated.get(i);
            if ("assistant".equals(msg.getRole()) && msg.isStreaming()) {
                if (!msg.isReasoningEnabled()) {
                    msg.startReasoning(System.currentTimeMillis());
                }
                if ("typing".equals(msg.getContentType())) {
                    msg.setContentType("text");
                }
                msg.appendReasoningContent(delta);
                messages.setValue(updated);
                return;
            }
        }
        bufferReasoningContent(delta);
    }

    private void copyAndFinishReasoning(Message streamingMsg, Message fullMessage) {
        if (fullMessage == null) {
            return;
        }
        long now = System.currentTimeMillis();
        boolean copied = false;
        if (streamingMsg != null && streamingMsg.isReasoningEnabled()) {
            long start = streamingMsg.getReasoningStartTime() > 0 ? streamingMsg.getReasoningStartTime() : now;
            fullMessage.startReasoning(start);
            fullMessage.appendReasoningContent(streamingMsg.getReasoningContent());
            copied = true;
        }
        if (hasPendingReasoningContent()
                && (fullMessage.getReasoningContent() == null || fullMessage.getReasoningContent().isEmpty())) {
            long start = pendingReasoning.getReasoningStartTime() > 0 ? pendingReasoning.getReasoningStartTime() : now;
            fullMessage.startReasoning(start);
            fullMessage.appendReasoningContent(pendingReasoning.getReasoningContent());
            copied = true;
        }
        if (copied) {
            fullMessage.finishReasoning(now);
            clearPendingReasoning();
        }
    }

    private boolean isReasoningDisplayEnabled() {
        return appContext != null && ApiKeyManager.isReasoningDisplayEnabled(appContext);
    }

    private void cancelPendingStreamContent() {
        List<Message> currentList = messages.getValue();
        if (currentList == null) return;
        List<Message> updated = new ArrayList<>(currentList);
        boolean removed = false;
        for (int i = updated.size() - 1; i >= 0; i--) {
            Message msg = updated.get(i);
            if ("assistant".equals(msg.getRole())
                    && ("typing".equals(msg.getContentType()) || msg.isStreaming())) {
                bufferReasoningFrom(msg);
                updated.remove(i);
                removed = true;
            }
        }
        if (removed) {
            messages.setValue(updated);
        }
    }

    private void bufferReasoningContent(String delta) {
        if (delta == null || delta.isEmpty()) {
            return;
        }
        if (pendingReasoning == null) {
            long now = System.currentTimeMillis();
            pendingReasoning = new Message(
                java.util.UUID.randomUUID().toString(),
                currentSessionId.getValue(), "assistant", "text", "", null, now);
            pendingReasoning.startReasoning(now);
        }
        pendingReasoning.appendReasoningContent(delta);
    }

    private void bufferReasoningFrom(Message source) {
        if (source == null || !source.isReasoningEnabled()) {
            return;
        }
        String content = source.getReasoningContent();
        if (content == null || content.isEmpty()) {
            return;
        }
        if (pendingReasoning == null) {
            long start = source.getReasoningStartTime() > 0
                ? source.getReasoningStartTime()
                : System.currentTimeMillis();
            pendingReasoning = new Message(
                java.util.UUID.randomUUID().toString(),
                currentSessionId.getValue(), "assistant", "text", "", null, start);
            pendingReasoning.startReasoning(start);
        }
        pendingReasoning.appendReasoningContent(content);
    }

    private void applyPendingReasoningToStreaming(Message target) {
        if (target == null || !hasPendingReasoningContent()) {
            return;
        }
        long start = pendingReasoning.getReasoningStartTime() > 0
            ? pendingReasoning.getReasoningStartTime()
            : System.currentTimeMillis();
        if (!target.isReasoningEnabled()) {
            target.startReasoning(start);
        }
        target.appendReasoningContent(pendingReasoning.getReasoningContent());
        clearPendingReasoning();
    }

    private boolean hasPendingReasoningContent() {
        return pendingReasoning != null
            && pendingReasoning.getReasoningContent() != null
            && !pendingReasoning.getReasoningContent().isEmpty();
    }

    private void clearPendingReasoning() {
        pendingReasoning = null;
    }

    public void retryLastMessage() {
        if (lastSentText != null) {
            sendText(lastSentText);
        }
    }
}
