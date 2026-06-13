package com.example.carchat.data.repository;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.Transformations;

import android.content.Context;

import com.example.carchat.R;
import com.example.carchat.data.local.ApiKeyManager;
import com.example.carchat.data.local.ReplyStylePromptBuilder;
import com.example.carchat.data.local.dao.MessageDao;
import com.example.carchat.data.local.dao.SessionDao;
import com.example.carchat.data.local.entity.MessageEntity;
import com.example.carchat.data.local.entity.SessionEntity;
import com.example.carchat.data.remote.ArkApiService;
import com.example.carchat.data.remote.dto.ChatRequest;
import com.example.carchat.domain.model.Message;
import com.example.carchat.domain.usecase.SendMessageUseCase;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import android.os.Handler;
import android.os.Looper;
import android.util.Log;

public class ChatRepository {
    private static final String TAG = "ChatRepository";
    private final Context context;
    private final MessageDao messageDao;
    private final SessionDao sessionDao;
    private final ArkApiService apiService;
    private final ExecutorService executor = Executors.newSingleThreadExecutor();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    public ChatRepository(Context context, MessageDao messageDao, SessionDao sessionDao,
                          ArkApiService apiService) {
        this.context = context.getApplicationContext();
        this.messageDao = messageDao;
        this.sessionDao = sessionDao;
        this.apiService = apiService;
    }

    public LiveData<List<Message>> getMessages(String sessionId) {
        return Transformations.map(
            messageDao.getMessagesBySessionId(sessionId),
            entities -> {
                List<Message> messages = new ArrayList<>();
                for (MessageEntity e : entities) {
                    messages.add(new Message(
                        e.getId(), e.getSessionId(), e.getRole(),
                        e.getContentType(), e.getContent(),
                        e.getFileUrl(), e.getCreatedAt()
                    ));
                }
                return messages;
            }
        );
    }

    public void loadMessages(String sessionId, int page, int pageSize,
                             MessageListCallback callback) {
        executor.execute(() -> {
            int offset = page * pageSize;
            List<MessageEntity> entities = messageDao.getMessagesBySessionIdPaged(
                sessionId, pageSize, offset);
            // Query returns DESC (newest first), reverse to ASC (chronological)
            java.util.Collections.reverse(entities);
            List<Message> list = new ArrayList<>();
            for (MessageEntity e : entities) {
                list.add(new Message(e.getId(), e.getSessionId(), e.getRole(),
                    e.getContentType(), e.getContent(), e.getFileUrl(), e.getCreatedAt()));
            }
            int totalCount = messageDao.getMessageCountSync(sessionId);
            boolean hasMore = totalCount > offset + entities.size();
            mainHandler.post(() -> callback.onLoaded(list, hasMore));
        });
    }

    public void sendMessage(String sessionId, String previousResponseId,
                            String userText, String contentType,
                            boolean webSearch, SendMessageUseCase.SendCallback callback) {
        executor.execute(() -> {
            // 1. Ensure session exists
            if (sessionDao.getSessionByIdSync(sessionId) == null) {
                SessionEntity se = new SessionEntity(truncateTitle(userText));
                se.setId(sessionId);
                sessionDao.insertSession(se);
            }

            // 2. Save user message locally (don't truncate images — base64 data must be complete)
            String contentToSave = "image".equals(contentType) ? userText : safeContent(userText);
            MessageEntity userMsg = new MessageEntity(
                sessionId, "user", contentType, contentToSave, null);
            messageDao.insertMessage(userMsg);

            // 2.5 Update session title from first message if still default
            SessionEntity session = sessionDao.getSessionByIdSync(sessionId);
            if (session != null) {
                String title = session.getTitle();
                if (title == null || title.isEmpty() || context.getString(R.string.new_session).equals(title)) {
                    session.setTitle(truncateTitle(userText));
                    session.setUpdatedAt(System.currentTimeMillis());
                    sessionDao.updateSession(session);
                }
            }

            // 3. Build API request — only send current message + system prompt if first round
            List<Map<String, Object>> inputList = new ArrayList<>();
            String systemPrompt = ApiKeyManager.getSystemPrompt(context);

            if (previousResponseId == null) {
                // 首轮：system 消息放入 input
                if (systemPrompt != null && !systemPrompt.isEmpty()) {
                    Map<String, Object> sysItem = new HashMap<>();
                    sysItem.put("role", "system");
                    sysItem.put("content", systemPrompt);
                    inputList.add(sysItem);
                }
            }
            // 后续轮次：system 消息由 previous_response_id 继承，不放入 input

            Map<String, Object> userItem = new HashMap<>();
            userItem.put("role", "user");
            if ("image".equals(contentType)) {
                List<Map<String, Object>> contentList = new ArrayList<>();
                Map<String, Object> imagePart = new HashMap<>();
                imagePart.put("type", "input_image");
                imagePart.put("image_url", contentToSave);
                contentList.add(imagePart);
                userItem.put("content", contentList);
            } else {
                userItem.put("content", contentToSave);
            }
            inputList.add(userItem);

            boolean enableReasoning = ApiKeyManager.isReasoningDisplayEnabled(context);
            ChatRequest request = new ChatRequest(
                ArkApiService.MODEL_ID,
                ReplyStylePromptBuilder.buildInstruction(ApiKeyManager.getReplyStyle(context)),
                inputList,
                previousResponseId,
                null, webSearch, true,
                enableReasoning
            );

            // 4. Create placeholder assistant message
            MessageEntity assistantMsg = new MessageEntity(
                sessionId, "assistant", "text", "", null);
            messageDao.insertMessage(assistantMsg);

            // 5. Stream API response
            final StringBuilder fullContent = new StringBuilder();
            apiService.streamChat(request, new ArkApiService.StreamCallback() {
                @Override
                public void onStreamContent(String delta) {
                    fullContent.append(delta);
                    mainHandler.post(() -> callback.onStreamContent(delta));
                }

                @Override
                public void onReasoningContent(String delta) {
                    mainHandler.post(() -> callback.onReasoningContent(delta));
                }

                @Override
                public void onToolCalls(java.util.List<com.example.carchat.data.remote.dto.ChatResponse.ToolCall> toolCalls) {
                    // TODO: 在 Task 7 (FunctionCallUseCase) 中实现工具调用处理
                    Log.d(TAG, "onToolCalls: " + toolCalls);
                }

                @Override
                public void onComplete() {
                    MessageEntity updated = new MessageEntity();
                    updated.setId(assistantMsg.getId());
                    updated.setSessionId(sessionId);
                    updated.setRole("assistant");
                    updated.setContentType("text");
                    updated.setContent(safeContent(fullContent.toString()));
                    updated.setFileUrl(null);
                    updated.setCreatedAt(assistantMsg.getCreatedAt());
                    messageDao.insertMessage(updated);

                    // Update session title from first user message if title is empty
                    Message domainMsg = new Message(
                        assistantMsg.getId(), sessionId, "assistant", "text",
                        fullContent.toString(), null, assistantMsg.getCreatedAt());
                    mainHandler.post(() -> callback.onComplete(domainMsg));
                }

                @Override
                public void onResponseId(String responseId) {
                    Log.d(TAG, "sendMessage onResponseId session=" + sessionId + " respId=" + responseId);
                    sessionDao.updateLastResponseId(sessionId, responseId);
                }

                @Override
                public void onError(String error) {
                    mainHandler.post(() -> callback.onError(error));
                }
            });
        });
    }

    public void saveMessageSync(Message domainMessage) {
        executor.execute(() -> {
            MessageEntity entity = new MessageEntity();
            entity.setId(domainMessage.getId());
            entity.setSessionId(domainMessage.getSessionId());
            entity.setRole(domainMessage.getRole());
            entity.setContentType(domainMessage.getContentType());
            entity.setContent(safeContent(domainMessage.getContent()));
            entity.setFileUrl(domainMessage.getFileUrl());
            entity.setCreatedAt(domainMessage.getCreatedAt());
            entity.setToolCallId(domainMessage.getToolCallId());
            if (domainMessage.getToolCalls() != null && !domainMessage.getToolCalls().isEmpty()) {
                entity.setToolCallsJson(new com.google.gson.Gson().toJson(domainMessage.getToolCalls()));
            }
            entity.setMode(domainMessage.getMode());
            entity.setOriginalUserText(domainMessage.getOriginalUserText());
            messageDao.insertMessage(entity);
        });
    }

    public void getMessageById(String messageId, SingleMessageCallback callback) {
        executor.execute(() -> {
            MessageEntity entity = messageDao.getMessageByIdSync(messageId);
            if (entity != null) {
                Message msg = new Message(
                    entity.getId(), entity.getSessionId(), entity.getRole(),
                    entity.getContentType(), entity.getContent(),
                    entity.getFileUrl(), entity.getCreatedAt()
                );
                mainHandler.post(() -> callback.onLoaded(msg));
            } else {
                mainHandler.post(() -> callback.onError("消息未找到"));
            }
        });
    }

    public void updateSessionTitle(String sessionId, String userText) {
        executor.execute(() -> {
            SessionEntity session = sessionDao.getSessionByIdSync(sessionId);
            if (session != null) {
                String title = session.getTitle();
                if (title == null || title.isEmpty() || context.getString(R.string.new_session).equals(title)) {
                    String newTitle = truncateTitle(userText);
                    long now = System.currentTimeMillis();
                    sessionDao.updateSessionTitleDirect(sessionId, newTitle, now);
                }
            }
        });
    }

    public void saveSessionLastResponseId(String sessionId, String responseId) {
        executor.execute(() -> sessionDao.updateLastResponseId(sessionId, responseId));
    }

    public void getSessionLastResponseId(String sessionId,
                                         java.util.function.Consumer<String> callback) {
        executor.execute(() -> {
            String lastId = sessionDao.getLastResponseId(sessionId);
            mainHandler.post(() -> callback.accept(lastId));
        });
    }

    private String safeContent(String text) {
        if (text == null) return "";
        // Android 9+ (API 28+) CursorWindow limit is 2MB; minSdk is 31
        int maxLen = 1048576; // 1MB limit for text content
        return text.length() > maxLen ? text.substring(0, maxLen) : text;
    }

    private String truncateTitle(String text) {
        if (text == null) return context.getString(R.string.new_session);
        return text.length() > 20 ? text.substring(0, 20) + "..." : text;
    }

    public interface MessageListCallback {
        void onLoaded(List<Message> messages, boolean hasMore);
    }

    public interface SingleMessageCallback {
        void onLoaded(Message message);
        void onError(String error);
    }
}
