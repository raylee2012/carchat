package com.example.carchat.ui.chat;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.MutableLiveData;
import androidx.lifecycle.ViewModel;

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

import dagger.hilt.android.lifecycle.HiltViewModel;

@HiltViewModel
public class ChatViewModel extends ViewModel {

    private final SendMessageUseCase sendMessageUseCase;
    private final FunctionCallUseCase functionCallUseCase;
    private final GetSessionsUseCase getSessionsUseCase;
    private final DeleteSessionUseCase deleteSessionUseCase;
    private final ChatRepository chatRepository;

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

    @Inject
    public ChatViewModel(SendMessageUseCase sendMessageUseCase,
                         FunctionCallUseCase functionCallUseCase,
                         GetSessionsUseCase getSessionsUseCase,
                         DeleteSessionUseCase deleteSessionUseCase,
                         ChatRepository chatRepository,
                         VehicleState vehicleState) {
        this.sendMessageUseCase = sendMessageUseCase;
        this.functionCallUseCase = functionCallUseCase;
        this.getSessionsUseCase = getSessionsUseCase;
        this.deleteSessionUseCase = deleteSessionUseCase;
        this.chatRepository = chatRepository;
        this.vehicleState = vehicleState;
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
        Message typingMsg = new Message(
            java.util.UUID.randomUUID().toString(),
            sid, "assistant", "typing", "", null,
            System.currentTimeMillis()
        );
        typingMsg.setStreaming(true);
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
                public void onStreamContent(String delta) {
                    // 婢跺秶鏁ら悳鐗堟箒 handleStreamContent 闁槒绶?                    handleStreamContent(delta, sid);
                }

                @Override
                public void onComplete(Message fullMessage) {
                    cancelPendingStreamContent();
                    List<Message> currentList = new ArrayList<>(messages.getValue());
                    for (int i = currentList.size() - 1; i >= 0; i--) {
                        Message msg = currentList.get(i);
                        if ("assistant".equals(msg.getRole()) && msg.isStreaming()) {
                            currentList.set(i, fullMessage);
                            for (int j = currentList.size() - 1; j >= 0; j--) {
                                Message m = currentList.get(j);
                                if ("tool_plan".equals(m.getContentType())) {
                                    m.setDecisionConsumer(null);
                                    break;
                                }
                            }
                            messages.setValue(currentList);
                            isLoading.setValue(false);
                            mLastAssistantText.setValue(fullMessage.getContent());
                            chatRepository.saveMessageSync(fullMessage);
                            injectNaviConfirmIfNeeded(sid, fullMessage.getCreatedAt(), beforeNavigationVersion);
                            return;
                        }
                    }
                    for (int i = currentList.size() - 1; i >= 0; i--) {
                        Message msg = currentList.get(i);
                        if ("tool_plan".equals(msg.getContentType())) {
                            msg.setDecisionConsumer(null);
                            break;
                        }
                    }
                    if (fullMessage.getContent() != null && !fullMessage.getContent().isEmpty()) {
                        currentList.add(fullMessage);
                    }
                    messages.setValue(currentList);
                    isLoading.setValue(false);
                    chatRepository.saveMessageSync(fullMessage);
                    injectNaviConfirmIfNeeded(sid, fullMessage.getCreatedAt(), beforeNavigationVersion);
                }

                @Override
                public void onError(String err) {
                    cancelPendingStreamContent();
                    List<Message> currentList = new ArrayList<>(messages.getValue());
                    boolean found = false;
                    for (int i = currentList.size() - 1; i >= 0; i--) {
                        Message msg = currentList.get(i);
                        if ("assistant".equals(msg.getRole()) && msg.isStreaming()) {
                            msg.setError(true);
                            msg.setStreaming(false);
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
                    for (int i = currentList.size() - 1; i >= 0; i--) {
                        Message msg = currentList.get(i);
                        if ("typing".equals(msg.getContentType()) || msg.isStreaming()) {
                            currentList.remove(i);
                            break;
                        }
                    }
                    /* 插入文本回复 */
                    Message textReply = new Message(
                        java.util.UUID.randomUUID().toString(),
                        sid, "assistant", "text", "已为您找到以下视频结果", null,
                        System.currentTimeMillis()
                    );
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
        // Replace the last typing indicator with text placeholder in-place to avoid
        // RecyclerView remove+insert animations causing a visual gap.
        boolean replacedTyping = false;
        for (int i = updated.size() - 1; i >= 0; i--) {
            if ("typing".equals(updated.get(i).getContentType())) {
                updated.get(i).setContentType("text");
                updated.get(i).setContent(delta);
                replacedTyping = true;
                break;
            }
        }

        if (!replacedTyping) {
            Message last = updated.isEmpty() ? null : updated.get(updated.size() - 1);
            if (last != null && "assistant".equals(last.getRole()) && last.isStreaming()) {
                last.setContent(last.getContent() + delta);
            } else {
                Message placeholder = new Message(
                    java.util.UUID.randomUUID().toString(),
                    sid, "assistant", "text", delta, null,
                    System.currentTimeMillis());
                placeholder.setStreaming(true);
                updated.add(placeholder);
            }
        }
        messages.setValue(updated);
    }

    private void cancelPendingStreamContent() {
        removeTypingIndicator();
    }

    public void retryLastMessage() {
        if (lastSentText != null) {
            sendText(lastSentText);
        }
    }
}