package com.example.carchat.ui.floatpanel;

import androidx.lifecycle.MutableLiveData;

import com.cornex.voicekit.VoiceKitManager;
import com.example.carchat.data.local.ApiKeyManager;
import com.example.carchat.domain.model.Message;
import com.example.carchat.domain.model.ToolCall;
import com.example.carchat.domain.model.ToolCallDecision;
import com.example.carchat.domain.model.VehicleState;
import com.example.carchat.domain.usecase.FunctionCallUseCase;
import com.example.carchat.ui.common.VideoSearchHelper;

import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.function.Consumer;

import javax.inject.Inject;
import javax.inject.Singleton;

import dagger.hilt.android.qualifiers.ApplicationContext;

@Singleton
public class FloatingChatViewModel {

    private final FunctionCallUseCase functionCallUseCase;
    private final android.content.Context appContext;
    private final VehicleState vehicleState;
    private final WindowOverlayManager windowOverlayManager;

    private final MutableLiveData<List<Message>> messages = new MutableLiveData<>(new ArrayList<>());
    private final MutableLiveData<Boolean> isLoading = new MutableLiveData<>(false);
    private final MutableLiveData<String> error = new MutableLiveData<>(null);

    private String sessionId;
    private String previousResponseId;
    private final AtomicBoolean isSending = new AtomicBoolean(false);

    private VoiceKitManager mVoiceKitManager;
    @Inject
    public FloatingChatViewModel(@ApplicationContext android.content.Context appContext,
                                 FunctionCallUseCase functionCallUseCase,
                                 VehicleState vehicleState,
                                 VoiceKitManager voiceKitManager,
                                 WindowOverlayManager windowOverlayManager) {
        this.appContext = appContext;
        this.functionCallUseCase = functionCallUseCase;
        this.vehicleState = vehicleState;
        this.mVoiceKitManager = voiceKitManager;
        this.windowOverlayManager = windowOverlayManager;
    }

    public MutableLiveData<List<Message>> getMessages() { return messages; }
    public MutableLiveData<Boolean> getIsLoading() { return isLoading; }
    public MutableLiveData<String> getError() { return error; }

    public void init() {
        sessionId = java.util.UUID.randomUUID().toString();
        previousResponseId = null;
        messages.setValue(new ArrayList<>());
        error.setValue(null);
        isSending.set(false);
    }

    public void sendText(String text) {
        if (text == null || text.trim().isEmpty()) return;
        if (!isSending.compareAndSet(false, true)) return;

        String trimmed = text.trim();
        String videoKeyword = VideoSearchHelper.extractVideoSearchKeyword(trimmed);
        if (videoKeyword != null) {
            if (sessionId == null) init();
            List<Message> current = currentMessagesCopy();
            long userCreatedAt = System.currentTimeMillis();
            current.add(new Message(
                java.util.UUID.randomUUID().toString(),
                sessionId, "user", "text", trimmed, null,
                userCreatedAt
            ));
            Message textReply = new Message(
                java.util.UUID.randomUUID().toString(),
                sessionId, "assistant", "text", "已为您找到以下视频结果", null,
                System.currentTimeMillis()
            );
            current.add(textReply);
            mVoiceKitManager.tts().startPlay("已为您找到以下视频结果");
            current.add(new Message(
                java.util.UUID.randomUUID().toString(),
                sessionId, "assistant", "video_search", videoKeyword, null,
                userCreatedAt + 1
            ));
            messages.setValue(current);
            isSending.set(false);
            return;
        }

        if (!ApiKeyManager.hasApiKey(appContext)) {
            isSending.set(false);
            error.setValue("璇峰厛璁剧疆 API Key");
            return;
        }
        isLoading.setValue(true);
        error.setValue(null);

        if (sessionId == null) init();

        List<Message> current = currentMessagesCopy();
        Message userMsg = new Message(
            java.util.UUID.randomUUID().toString(),
            sessionId, "user", "text", trimmed, null,
            System.currentTimeMillis()
        );
        current.add(userMsg);

        boolean showReasoning = ApiKeyManager.isReasoningDisplayEnabled(appContext);
        Message typingMsg = new Message(
            java.util.UUID.randomUUID().toString(),
            sessionId, "assistant", showReasoning ? "text" : "typing", "", null,
            System.currentTimeMillis()
        );
        typingMsg.setStreaming(true);
        if (showReasoning) {
            typingMsg.startReasoning(System.currentTimeMillis());
        }
        current.add(typingMsg);
        messages.setValue(current);

        int beforeNavigationVersion = vehicleState.getNavigationChangeVersion();
        windowOverlayManager.beginAutoShowVehicleChanges();
        functionCallUseCase.execute(sessionId, previousResponseId, trimmed, "text", false,
            new FunctionCallUseCase.FunctionCallCallback() {
                @Override
                public void onToolPlan(List<ToolCall> plan, Consumer<List<ToolCallDecision>> onDecision) {
                    List<Message> currentList = currentMessagesCopy();
                    // Remove pending assistant placeholders before showing a tool plan.
                    for (int i = currentList.size() - 1; i >= 0; i--) {
                        Message msg = currentList.get(i);
                        if ("assistant".equals(msg.getRole())
                                && ("typing".equals(msg.getContentType()) || msg.isStreaming())) {
                            currentList.remove(i);
                        }
                    }
                    Message planMsg = new Message(
                        java.util.UUID.randomUUID().toString(),
                        sessionId, "assistant", "tool_plan", "", null,
                        System.currentTimeMillis()
                    );
                    planMsg.setToolCalls(plan);
                    Consumer<List<ToolCallDecision>> wrappedDecision = decisions -> {
                        planMsg.setDecisionConsumer(null);
                        onDecision.accept(decisions);
                    };
                    planMsg.setDecisionConsumer(wrappedDecision);
                    currentList.add(planMsg);
                    messages.setValue(currentList);
                }

                @Override
                public void onReasoningContent(String delta) {
                    List<Message> currentList = currentMessagesCopy();
                    for (int i = currentList.size() - 1; i >= 0; i--) {
                        Message msg = currentList.get(i);
                        if ("assistant".equals(msg.getRole()) && msg.isStreaming()) {
                            if (!msg.isReasoningEnabled()) {
                                msg.startReasoning(System.currentTimeMillis());
                            }
                            if ("typing".equals(msg.getContentType())) {
                                msg.setContentType("text");
                            }
                            msg.appendReasoningContent(delta);
                            messages.setValue(currentList);
                            return;
                        }
                    }
                }

                @Override
                public void onStreamContent(String delta) {
                    List<Message> currentList = currentMessagesCopy();
                    // Replace last typing indicator with text placeholder in-place
                    boolean replaced = false;
                    for (int i = currentList.size() - 1; i >= 0; i--) {
                        if ("typing".equals(currentList.get(i).getContentType())) {
                            currentList.get(i).setContentType("text");
                            currentList.get(i).setContent(delta == null ? "" : delta);
                            replaced = true;
                            break;
                        }
                    }
                    if (!replaced) {
                        Message last = currentList.isEmpty() ? null : currentList.get(currentList.size() - 1);
                        if (last != null && "assistant".equals(last.getRole()) && last.isStreaming()) {
                            String currentContent = last.getContent() == null ? "" : last.getContent();
                            String safeDelta = delta == null ? "" : delta;
                            last.setContent(currentContent + safeDelta);
                        } else {
                            Message placeholder = new Message(
                                java.util.UUID.randomUUID().toString(),
                                sessionId, "assistant", "text", delta == null ? "" : delta, null,
                                System.currentTimeMillis()
                            );
                            placeholder.setStreaming(true);
                            if (ApiKeyManager.isReasoningDisplayEnabled(appContext)) {
                                placeholder.startReasoning(System.currentTimeMillis());
                            }
                            currentList.add(placeholder);
                        }
                    }
                    messages.setValue(currentList);
                }

                @Override
                public void onComplete(Message fullMessage) {
                    if (fullMessage == null) {
                        isLoading.setValue(false);
                        isSending.set(false);
                        windowOverlayManager.endAutoShowVehicleChanges();
                        return;
                    }
                    List<Message> currentList = currentMessagesCopy();
                    boolean replaced = false;
                    for (int i = currentList.size() - 1; i >= 0; i--) {
                        if ("typing".equals(currentList.get(i).getContentType())
                                || (currentList.get(i).isStreaming())) {
                            copyAndFinishReasoning(currentList.get(i), fullMessage);
                            fullMessage.setStreaming(false);
                            currentList.set(i, fullMessage);
                            replaced = true;
                            break;
                        }
                    }
                    if (!replaced && fullMessage.getContent() != null && !fullMessage.getContent().isEmpty()) {
                        fullMessage.setStreaming(false);
                        currentList.add(fullMessage);
                    }
                    messages.setValue(currentList);
                    isLoading.setValue(false);
                    isSending.set(false);
                    windowOverlayManager.endAutoShowVehicleChanges();
                    injectNaviConfirmIfNeeded(fullMessage.getCreatedAt(), beforeNavigationVersion);
                    String ttsText = fullMessage.getContent() == null ? "" : fullMessage.getContent();
                    if (!ttsText.isEmpty()) {
                        mVoiceKitManager.tts().startPlay(ttsText);
                    }
                }

                @Override
                public void onError(String err) {
                    List<Message> currentList = currentMessagesCopy();
                    for (int i = currentList.size() - 1; i >= 0; i--) {
                        Message msg = currentList.get(i);
                        if ("typing".equals(msg.getContentType()) || msg.isStreaming()) {
                            msg.setError(true);
                            msg.setStreaming(false);
                            msg.clearReasoning();
                            msg.setContent("[閿欒: " + err + "]");
                            break;
                        }
                    }
                    messages.setValue(currentList);
                    error.setValue(err);
                    isLoading.setValue(false);
                    isSending.set(false);
                    windowOverlayManager.endAutoShowVehicleChanges();
                }

                @Override
                public void onToolExecutionStarted() {
                    // Keep existing streaming content visible, no need to add another typing indicator.
                }

                @Override
                public void onResponseId(String responseId) {
                    previousResponseId = responseId;
                }

                @Override
                public void onVideoSearch(String keyword) {
                    /* 视频搜索标记触发：删除 typing 消息，插入视频搜索卡片 */
                    List<Message> currentList = currentMessagesCopy();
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
                        sessionId, "assistant", "text", "已为您找到以下视频结果", null,
                        System.currentTimeMillis()
                    );
                    copyAndFinishReasoning(reasoningSource, textReply);
                    currentList.add(textReply);
                    mVoiceKitManager.tts().startPlay("已为您找到以下视频结果");
                    /* 插入视频搜索卡片 */
                    Message card = new Message(
                        java.util.UUID.randomUUID().toString(),
                        sessionId, "assistant", "video_search", keyword, null,
                        System.currentTimeMillis()
                    );
                    currentList.add(card);
                    messages.setValue(currentList);
                    isLoading.setValue(false);
                    isSending.set(false);
                    windowOverlayManager.endAutoShowVehicleChanges();
                }
            });
    }

    public void clearError() {
        error.setValue(null);
    }

    public boolean isBusy() {
        return Boolean.TRUE.equals(isLoading.getValue());
    }

    private void injectNaviConfirmIfNeeded(long afterCreatedAt, int beforeNavigationVersion) {
        if (!shouldInjectNaviConfirm(beforeNavigationVersion)) return;
        String dest = vehicleState.getDestination();
        if (dest == null || dest.isEmpty()) return;

        List<Message> currentList = currentMessagesCopy();
        for (int i = currentList.size() - 1; i >= 0; i--) {
            if ("navi_confirm".equals(currentList.get(i).getContentType())) {
                currentList.remove(i);
            }
        }
        String content = dest + "|"
            + (vehicleState.getDistance() != null ? vehicleState.getDistance() : "") + "|"
            + (vehicleState.getEta() != null ? vehicleState.getEta() : "") + "|"
            + vehicleState.getLatitude() + "|"
            + vehicleState.getLongitude() + "|"
            + vehicleState.getBattery() + "|"
            + vehicleState.getRange();
        Message card = new Message(
            java.util.UUID.randomUUID().toString(),
            sessionId, "assistant", "navi_confirm", content, null,
            Math.max(System.currentTimeMillis(), afterCreatedAt + 1)
        );
        currentList.add(card);
        messages.setValue(currentList);
    }

    boolean shouldInjectNaviConfirm(int beforeNavigationVersion) {
        return vehicleState.hasNavi()
            && vehicleState.hasCoordinates()
            && vehicleState.getNavigationChangeVersion() > beforeNavigationVersion;
    }

    private List<Message> currentMessagesCopy() {
        List<Message> value = messages.getValue();
        return value == null ? new ArrayList<>() : new ArrayList<>(value);
    }

    private void copyAndFinishReasoning(Message streamingMsg, Message fullMessage) {
        if (streamingMsg == null || fullMessage == null || !streamingMsg.isReasoningEnabled()) {
            return;
        }
        long now = System.currentTimeMillis();
        long start = streamingMsg.getReasoningStartTime() > 0 ? streamingMsg.getReasoningStartTime() : now;
        fullMessage.startReasoning(start);
        fullMessage.appendReasoningContent(streamingMsg.getReasoningContent());
        fullMessage.finishReasoning(now);
    }
}
