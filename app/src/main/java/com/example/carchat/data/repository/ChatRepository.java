package com.example.carchat.data.repository;

import androidx.lifecycle.LiveData;
import androidx.lifecycle.Transformations;

import android.content.Context;

import com.example.carchat.data.local.ApiKeyManager;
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

    public void sendMessage(String sessionId, String userText, String contentType,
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
                if (title == null || title.isEmpty() || "新对话".equals(title)) {
                    session.setTitle(truncateTitle(userText));
                    session.setUpdatedAt(System.currentTimeMillis());
                    sessionDao.updateSession(session);
                }
            }

            // 3. Build API request — trim old messages if token budget exceeded
            List<MessageEntity> fullHistory = messageDao.getMessagesBySessionIdSync(sessionId);
            int maxChars = 80000;  // ~40K tokens estimated (2 chars/token)
            int totalChars = 0;
            for (MessageEntity m : fullHistory) {
                if (m.getContent() != null) totalChars += m.getContent().length();
            }
            int fromIndex = 0;
            if (totalChars > maxChars) {
                int running = 0;
                for (int i = fullHistory.size() - 1; i >= 0; i--) {
                    String c = fullHistory.get(i).getContent();
                    if (c != null) running += c.length();
                    if (running > maxChars) { fromIndex = i + 1; break; }
                }
            }
            List<MessageEntity> history = fullHistory.subList(fromIndex, fullHistory.size());
            List<Map<String, Object>> inputList = new ArrayList<>();
            for (MessageEntity msg : history) {
                String c = msg.getContent();
                if (c == null || c.isEmpty()) continue;
                Map<String, Object> item = new HashMap<>();
                item.put("role", msg.getRole());
                if ("image".equals(msg.getContentType())) {
                    // Responses API requires structured content for images
                    List<Map<String, Object>> contentList = new ArrayList<>();
                    Map<String, Object> imagePart = new HashMap<>();
                    imagePart.put("type", "input_image");
                    imagePart.put("image_url", c);
                    contentList.add(imagePart);
                    item.put("content", contentList);
                } else {
                    item.put("content", c);
                }
                inputList.add(item);
            }

            String systemPrompt = ApiKeyManager.getSystemPrompt(context);
            ChatRequest request = new ChatRequest(
                "doubao-seed-2-0-lite-260428",
                systemPrompt,
                inputList, null, webSearch, true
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
                if (title == null || title.isEmpty() || "新对话".equals(title)) {
                    String newTitle = truncateTitle(userText);
                    long now = System.currentTimeMillis();
                    sessionDao.updateSessionTitleDirect(sessionId, newTitle, now);
                }
            }
        });
    }

    private String safeContent(String text) {
        if (text == null) return "";
        // Android 9+ (API 28+) CursorWindow limit is 2MB; minSdk is 31
        int maxLen = 1048576; // 1MB limit for text content
        return text.length() > maxLen ? text.substring(0, maxLen) : text;
    }

    private String truncateTitle(String text) {
        if (text == null) return "新对话";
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
