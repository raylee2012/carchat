# previous_response_id 多轮对话实现计划

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 利用 Responses API 的 `previous_response_id` 参数替代手动拼装历史消息，实现多轮对话上下文管理。

**Architecture:** 10 个文件改动，遵循现有 MVVM + UseCase + Repository 模式。system prompt 从 `instructions` 迁移到 `input[0]` 的 system 角色消息；`response.created` SSE 事件中提取 response.id 通过回调链保存到 DB 和内存缓存。

**Tech Stack:** Java, Room, OkHttp SSE, Gson, Hilt DI

---

### 前置说明

`FunctionCallUseCase` 是实际发消息的主路径（ChatViewModel 调用）。`SendMessageUseCase → ChatRepository.sendMessage()` 是辅助路径。两个路径都需要支持 `previous_response_id`。

编译验证命令：`.\gradlew.bat assembleRelease`

---

### Task 1: ChatRequest.java — 新增 previous_response_id 字段

**Files:**
- Modify: `app/src/main/java/com/example/carchat/data/remote/dto/ChatRequest.java`

- [ ] **Step 1: 读取当前文件**

已理解：两个构造器（6参和7参），字段：model, instructions, input, toolsJson, stream, thinking。

- [ ] **Step 2: 修改 ChatRequest.java**

在类中添加字段 `previousResponseId`，修改构造器（去掉 instructions 参数，替换为 previousResponseId），保留 getter：

```java
package com.example.carchat.data.remote.dto;

import com.google.gson.annotations.SerializedName;
import java.util.List;
import java.util.Map;

public class ChatRequest {
    private String model;
    private String instructions;
    private List<Map<String, Object>> input;
    @SerializedName("previous_response_id")
    private String previousResponseId;
    @SerializedName("tools")
    private com.google.gson.JsonArray toolsJson;
    private boolean stream;
    private com.google.gson.JsonObject thinking;

    public static class Tool {
        @SerializedName("type")
        private String type;

        public Tool(String type) { this.type = type; }
        public String getType() { return type; }
    }

    public ChatRequest(String model, String instructions,
                       List<Map<String, Object>> input,
                       com.google.gson.JsonArray toolsJson,
                       boolean webSearch, boolean stream,
                       boolean disableThinking) {
        this(model, instructions, input, null, toolsJson, webSearch, stream, disableThinking);
    }

    public ChatRequest(String model, String instructions,
                       List<Map<String, Object>> input,
                       String previousResponseId,
                       com.google.gson.JsonArray toolsJson,
                       boolean webSearch, boolean stream,
                       boolean disableThinking) {
        this.model = model;
        this.instructions = instructions;
        this.input = input;
        this.previousResponseId = previousResponseId;
        this.toolsJson = toolsJson;
        this.stream = stream;
        if (webSearch) {
            if (this.toolsJson == null) {
                this.toolsJson = new com.google.gson.JsonArray();
            }
            com.google.gson.JsonObject webSearchTool = new com.google.gson.JsonObject();
            webSearchTool.addProperty("type", "web_search");
            this.toolsJson.add(webSearchTool);
        }
        if (disableThinking) {
            this.thinking = new com.google.gson.JsonObject();
            this.thinking.addProperty("type", "disabled");
        }
    }

    public String getModel() { return model; }
    public String getInstructions() { return instructions; }
    public List<Map<String, Object>> getInput() { return input; }
    public String getPreviousResponseId() { return previousResponseId; }
    public com.google.gson.JsonArray getToolsJson() { return toolsJson; }
    public boolean isStream() { return stream; }
}
```

关键变化：
- 新增 `@SerializedName("previous_response_id") private String previousResponseId;`
- 新增 getter `getPreviousResponseId()`
- 7参构造器增加 `previousResponseId` 参数（第4位）
- 原有 6参构造器的调用者（ChatRepository.sendMessage）后续步骤中会改为调用 7参构造器

- [ ] **Step 3: 编译验证**

```bash
.\gradlew.bat assembleRelease
```
预期：BUILD SUCCESSFUL

- [ ] **Step 4: 如果编译失败，检查错误信息并修复**

---

### Task 2: SessionEntity.java — 新增 lastResponseId 字段

**Files:**
- Modify: `app/src/main/java/com/example/carchat/data/local/entity/SessionEntity.java`

- [ ] **Step 1: 修改 SessionEntity.java**

在现有字段后添加 `lastResponseId` 字段及 getter/setter：

```java
package com.example.carchat.data.local.entity;

import androidx.annotation.NonNull;
import androidx.room.ColumnInfo;
import androidx.room.Entity;
import androidx.room.Ignore;
import androidx.room.PrimaryKey;
import java.util.UUID;

@Entity(tableName = "sessions")
public class SessionEntity {
    @PrimaryKey @NonNull
    private String id;
    private String title;
    private long createdAt;
    private long updatedAt;
    @ColumnInfo(name = "last_response_id")
    private String lastResponseId;

    @Ignore
    public SessionEntity() {
        this.id = UUID.randomUUID().toString();
    }

    public SessionEntity(String title) {
        this.id = UUID.randomUUID().toString();
        this.title = title;
        this.createdAt = System.currentTimeMillis();
        this.updatedAt = this.createdAt;
    }

    @NonNull
    public String getId() { return id; }
    public void setId(@NonNull String id) { this.id = id; }
    public String getTitle() { return title; }
    public void setTitle(String title) { this.title = title; }
    public long getCreatedAt() { return createdAt; }
    public void setCreatedAt(long createdAt) { this.createdAt = createdAt; }
    public long getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(long updatedAt) { this.updatedAt = updatedAt; }
    public String getLastResponseId() { return lastResponseId; }
    public void setLastResponseId(String lastResponseId) { this.lastResponseId = lastResponseId; }
}
```

- [ ] **Step 2: 编译验证**

```bash
.\gradlew.bat assembleRelease
```
预期：BUILD SUCCESSFUL（Room 编译期会校验 @ColumnInfo 注解）

---

### Task 3: SessionDao.java — 新增更新/查询 lastResponseId

**Files:**
- Modify: `app/src/main/java/com/example/carchat/data/local/dao/SessionDao.java`

- [ ] **Step 1: 修改 SessionDao.java**

在接口中添加两个方法：

```java
package com.example.carchat.data.local.dao;

import androidx.lifecycle.LiveData;
import androidx.room.*;
import com.example.carchat.data.local.entity.SessionEntity;
import java.util.List;

@Dao
public interface SessionDao {
    @Query("SELECT * FROM sessions ORDER BY updatedAt DESC")
    LiveData<List<SessionEntity>> getAllSessions();

    @Query("SELECT * FROM sessions WHERE id = :id LIMIT 1")
    LiveData<SessionEntity> getSessionById(String id);

    @Query("SELECT * FROM sessions WHERE id = :id LIMIT 1")
    SessionEntity getSessionByIdSync(String id);

    @Insert(onConflict = OnConflictStrategy.REPLACE)
    void insertSession(SessionEntity session);

    @Update
    void updateSession(SessionEntity session);

    @Query("UPDATE sessions SET title = :title, updatedAt = :updatedAt WHERE id = :id")
    void updateSessionTitleDirect(String id, String title, long updatedAt);

    @Delete
    void deleteSession(SessionEntity session);

    @Query("DELETE FROM sessions WHERE id = :id")
    void deleteSessionById(String id);

    @Query("SELECT * FROM sessions ORDER BY updatedAt DESC LIMIT 1")
    LiveData<SessionEntity> getLatestSession();

    @Query("UPDATE sessions SET last_response_id = :responseId WHERE id = :sessionId")
    void updateLastResponseId(String sessionId, String responseId);

    @Query("SELECT last_response_id FROM sessions WHERE id = :sessionId LIMIT 1")
    String getLastResponseId(String sessionId);
}
```

在现有方法末尾（`@Query("SELECT * FROM sessions ORDER BY updatedAt DESC LIMIT 1")` 之后，`}` 之前）添加两个方法。

- [ ] **Step 2: 编译验证**

```bash
.\gradlew.bat assembleRelease
```
预期：BUILD SUCCESSFUL

---

### Task 4: AppDatabase.java — 版本迁移 v2→v3

**Files:**
- Modify: `app/src/main/java/com/example/carchat/data/local/AppDatabase.java`

- [ ] **Step 1: 修改 AppDatabase.java**

版本号从 2 改为 3，添加 MIGRATION_2_3：

```java
package com.example.carchat.data.local;

import android.content.Context;
import androidx.annotation.NonNull;
import androidx.room.Database;
import androidx.room.Room;
import androidx.room.RoomDatabase;
import androidx.room.migration.Migration;
import androidx.sqlite.db.SupportSQLiteDatabase;
import com.example.carchat.data.local.dao.MessageDao;
import com.example.carchat.data.local.dao.SessionDao;
import com.example.carchat.data.local.entity.MessageEntity;
import com.example.carchat.data.local.entity.SessionEntity;

@Database(entities = {SessionEntity.class, MessageEntity.class}, version = 3, exportSchema = false)
public abstract class AppDatabase extends RoomDatabase {
    private static volatile AppDatabase INSTANCE;

    public abstract SessionDao sessionDao();
    public abstract MessageDao messageDao();

    public static AppDatabase getInstance(Context context) {
        if (INSTANCE == null) {
            synchronized (AppDatabase.class) {
                if (INSTANCE == null) {
                    INSTANCE = Room.databaseBuilder(
                        context.getApplicationContext(),
                        AppDatabase.class,
                        "carchat_db"
                    ).addMigrations(MIGRATION_1_2, MIGRATION_2_3).build();
                }
            }
        }
        return INSTANCE;
    }

    static final Migration MIGRATION_1_2 = new Migration(1, 2) {
        @Override
        public void migrate(@NonNull SupportSQLiteDatabase db) {
            db.execSQL("ALTER TABLE messages ADD COLUMN tool_call_id TEXT");
            db.execSQL("ALTER TABLE messages ADD COLUMN tool_calls_json TEXT");
            db.execSQL("ALTER TABLE messages ADD COLUMN mode TEXT");
            db.execSQL("ALTER TABLE messages ADD COLUMN original_user_text TEXT");
        }
    };

    static final Migration MIGRATION_2_3 = new Migration(2, 3) {
        @Override
        public void migrate(@NonNull SupportSQLiteDatabase db) {
            db.execSQL("ALTER TABLE sessions ADD COLUMN last_response_id TEXT");
        }
    };
}
```

关键变化：
- `version = 2` → `version = 3`
- `.addMigrations(MIGRATION_1_2)` → `.addMigrations(MIGRATION_1_2, MIGRATION_2_3)`
- 新增 `MIGRATION_2_3`

- [ ] **Step 2: 编译验证**

```bash
.\gradlew.bat assembleRelease
```
预期：BUILD SUCCESSFUL

---

### Task 5: ArkApiService.java — StreamCallback 加 onResponseId

**Files:**
- Modify: `app/src/main/java/com/example/carchat/data/remote/ArkApiService.java`

- [ ] **Step 1: 修改 StreamCallback 接口**

在 `StreamCallback` 接口末尾添加 `onResponseId` 默认方法。找到：

```java
    public interface StreamCallback {
        void onStreamContent(String delta);
        void onToolCalls(java.util.List<com.example.carchat.data.remote.dto.ChatResponse.ToolCall> toolCalls);
        void onComplete();
        void onError(String error);
    }
```

改为：

```java
    public interface StreamCallback {
        void onStreamContent(String delta);
        void onToolCalls(java.util.List<com.example.carchat.data.remote.dto.ChatResponse.ToolCall> toolCalls);
        void onComplete();
        void onError(String error);
        default void onResponseId(String responseId) {}
    }
```

- [ ] **Step 2: 修改 response.created 事件处理**

在 `onEvent` 方法中找到这段代码（约第 90-93 行）：

```java
                    } else if ("response.created".equals(typeStr) || "response.in_progress".equals(typeStr)
                            || "response.reasoning_summary_part.added".equals(typeStr)
                            || "response.reasoning_summary_text.done".equals(typeStr)
                            || "response.output_item.done".equals(typeStr)
                            || "response.function_call_arguments.done".equals(typeStr)) {
                        Log.d(TAG, "SSE lifecycle: " + typeStr);
                    }
```

改为分拆处理 `response.created`，从 `response.id` 提取响应 ID：

```java
                    } else if ("response.created".equals(typeStr)) {
                        Log.d(TAG, "SSE lifecycle: " + typeStr);
                        if (obj.has("response") && obj.get("response").isJsonObject()) {
                            com.google.gson.JsonObject respObj = obj.get("response").getAsJsonObject();
                            if (respObj.has("id")) {
                                String respId = respObj.get("id").getAsString();
                                Log.d(TAG, "SSE response.id=" + respId);
                                callback.onResponseId(respId);
                            }
                        }
                    } else if ("response.in_progress".equals(typeStr)
                            || "response.reasoning_summary_part.added".equals(typeStr)
                            || "response.reasoning_summary_text.done".equals(typeStr)
                            || "response.output_item.done".equals(typeStr)
                            || "response.function_call_arguments.done".equals(typeStr)) {
                        Log.d(TAG, "SSE lifecycle: " + typeStr);
                    }
```

- [ ] **Step 3: 编译验证**

```bash
.\gradlew.bat assembleRelease
```
预期：BUILD SUCCESSFUL

---

### Task 6: ChatRepository.java — 改造 sendMessage + 新增持久化方法

**Files:**
- Modify: `app/src/main/java/com/example/carchat/data/repository/ChatRepository.java`

这个文件改动最多，分为三个子步骤。

- [ ] **Step 1: 新增 saveSessionLastResponseId / getSessionLastResponseId 方法**

在文件末尾 `truncateTitle` 方法之后，接口定义之前，添加两个方法：

```java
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
```

- [ ] **Step 2: 修改 sendMessage 方法签名和消息拼装逻辑**

**方法签名修改**（约第 80-83 行）。找到：

```java
    public void sendMessage(String sessionId, String userText, String contentType,
                            boolean webSearch, SendMessageUseCase.SendCallback callback) {
```

改为：

```java
    public void sendMessage(String sessionId, String previousResponseId,
                            String userText, String contentType,
                            boolean webSearch, SendMessageUseCase.SendCallback callback) {
```

**消息拼装逻辑修改**（约第 115-135 行）。找到构建 `inputList` 和 `ChatRequest` 的部分。目前的逻辑是遍历 `history` 构建 `inputList`，然后传入 `instructions`。改为：

- 当 `previousResponseId == null`（首轮）：inputList 中包含 system 消息 + 当前用户消息
- 当 `previousResponseId != null`（后续轮次）：inputList 仅为当前用户消息
- ChatRequest 构造器传入 previousResponseId、移除此处的 instructions 参数

具体修改：找到：

```java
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
```

替换为：

```java
            String systemPrompt = ApiKeyManager.getSystemPrompt(context);

            if (previousResponseId == null) {
                // 首轮：system 消息 + 用户消息，无 previous_response_id
                if (systemPrompt != null && !systemPrompt.isEmpty()) {
                    Map<String, Object> sysItem = new HashMap<>();
                    sysItem.put("role", "system");
                    sysItem.put("content", systemPrompt);
                    inputList.add(sysItem);
                }
            }
            // 后续轮次：仅用户消息，不在 input 中加 system 消息（由 previous_response_id 继承）

            String c = userText; // 当前消息内容
            Map<String, Object> userItem = new HashMap<>();
            userItem.put("role", "user");
            if ("image".equals(contentType)) {
                List<Map<String, Object>> contentList = new ArrayList<>();
                Map<String, Object> imagePart = new HashMap<>();
                imagePart.put("type", "input_image");
                imagePart.put("image_url", c);
                contentList.add(imagePart);
                userItem.put("content", contentList);
            } else {
                userItem.put("content", c);
            }
            inputList.add(userItem);

            ChatRequest request = new ChatRequest(
                "doubao-seed-2-0-lite-260428",
                null,
                inputList,
                previousResponseId,
                null, webSearch, true,
                false
            );
```

注意：移除了 `history` 的遍历组装逻辑（不再需要），移除了 `instructions` 参数（传 null），增加了 `previousResponseId` 参数。

- [ ] **Step 3: 在 StreamCallback 匿名类中实现 onResponseId**

在 `sendMessage` 方法的 `apiService.streamChat(request, new ArkApiService.StreamCallback() { ... })` 匿名类中，添加 `onResponseId` 的实现。在 `onComplete` 方法后面添加：

```java
                @Override
                public void onResponseId(String responseId) {
                    Log.d(TAG, "sendMessage onResponseId session=" + sessionId + " respId=" + responseId);
                    sessionDao.updateLastResponseId(sessionId, responseId);
                }
```

注意：`sessionDao.updateLastResponseId()` 在 executor 线程中被调用，但这是 Room DAO 的同步方法，在 `executor.execute(() -> { ... })` 包裹的代码内可以安全调用。

- [ ] **Step 4: 编译验证**

```bash
.\gradlew.bat assembleRelease
```
预期：BUILD SUCCESSFUL

---

### Task 7: SendMessageUseCase + SendMessageUseCaseImpl — 透传 previousResponseId

**Files:**
- Modify: `app/src/main/java/com/example/carchat/domain/usecase/SendMessageUseCase.java`
- Modify: `app/src/main/java/com/example/carchat/domain/usecase/SendMessageUseCaseImpl.java`

- [ ] **Step 1: 修改 SendMessageUseCase 接口**

```java
package com.example.carchat.domain.usecase;

import com.example.carchat.domain.model.Message;

public interface SendMessageUseCase {
    void execute(String sessionId, String previousResponseId, String text,
                 String contentType, boolean webSearch, SendCallback callback);

    interface SendCallback {
        void onStreamContent(String delta);
        void onComplete(Message fullMessage);
        void onError(String error);
    }
}
```

- [ ] **Step 2: 修改 SendMessageUseCaseImpl**

```java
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
```

- [ ] **Step 3: 编译验证**

```bash
.\gradlew.bat assembleRelease
```
预期：BUILD SUCCESSFUL

---

### Task 8: FunctionCallUseCase.java — 改造主发消息路径

**Files:**
- Modify: `app/src/main/java/com/example/carchat/domain/usecase/FunctionCallUseCase.java`

- [ ] **Step 1: 修改 execute 方法签名和 FunctionCallCallback**

修改 `FunctionCallCallback` 接口，添加 `onResponseId` 默认方法。找到（约第 42-47 行）：

```java
    public interface FunctionCallCallback {
        void onToolPlan(List<ToolCall> plan, Consumer<List<ToolCallDecision>> onDecision);
        void onStreamContent(String delta);
        void onComplete(Message finalMessage);
        void onError(String error);
    }
```

改为：

```java
    public interface FunctionCallCallback {
        void onToolPlan(List<ToolCall> plan, Consumer<List<ToolCallDecision>> onDecision);
        void onStreamContent(String delta);
        void onComplete(Message finalMessage);
        void onError(String error);
        default void onResponseId(String responseId) {}
    }
```

修改 `execute` 方法签名，添加 `previousResponseId` 参数。找到（约第 49-50 行）：

```java
    public void execute(String sessionId, String userText, String contentType,
                        boolean webSearch, FunctionCallCallback callback) {
```

改为：

```java
    public void execute(String sessionId, String previousResponseId,
                        String userText, String contentType,
                        boolean webSearch, FunctionCallCallback callback) {
```

- [ ] **Step 2: 修改第一次 ChatRequest 构建逻辑**

找到第一次构建 ChatRequest 的代码（约第 52-67 行）。目前：

```java
        List<Map<String, Object>> input = new ArrayList<>();
        Map<String, Object> userMsg = new java.util.LinkedHashMap<>();
        userMsg.put("type", "message");
        userMsg.put("role", "user");
        userMsg.put("content", userText);
        input.add(userMsg);

        String systemPrompt = buildSystemPrompt();
        JsonArray tools = toolRegistry.toApiSchema();
        Log.d(TAG, "tools schema size=" + tools.size());

        ChatRequest request = new ChatRequest(
            "doubao-seed-2-0-pro-260215",
            systemPrompt,
            input,
            tools,
            webSearch,
            true,
            true
        );
```

改为：

```java
        List<Map<String, Object>> input = new ArrayList<>();
        String systemPrompt = buildSystemPrompt();

        if (previousResponseId == null) {
            // 首轮：system 消息放入 input
            Map<String, Object> sysMsg = new java.util.LinkedHashMap<>();
            sysMsg.put("type", "message");
            sysMsg.put("role", "system");
            sysMsg.put("content", systemPrompt);
            input.add(sysMsg);
        }
        // 后续轮次：system 消息由 previous_response_id 继承，不放入 input

        Map<String, Object> userMsg = new java.util.LinkedHashMap<>();
        userMsg.put("type", "message");
        userMsg.put("role", "user");
        userMsg.put("content", userText);
        input.add(userMsg);

        JsonArray tools = toolRegistry.toApiSchema();
        Log.d(TAG, "tools schema size=" + tools.size() + " previousResponseId=" + previousResponseId);

        ChatRequest request = new ChatRequest(
            "doubao-seed-2-0-pro-260215",
            null,
            input,
            previousResponseId,
            tools,
            webSearch,
            true,
            true
        );
```

- [ ] **Step 3: 在第一次 StreamCallback 中转发 onResponseId**

在第一次 `apiService.streamChat(request, new ArkApiService.StreamCallback() { ... })` 匿名类中，添加 `onResponseId` 实现。共需在**两处** StreamCallback 匿名类中添加。

**第一处 StreamCallback**（第一次请求，约第 69-120 行）：在 `onError` 方法之前添加：

```java
            @Override
            public void onResponseId(String responseId) {
                Log.d(TAG, "firstRequest onResponseId: " + responseId);
                mainHandler.post(() -> callback.onResponseId(responseId));
            }
```

**第二处 StreamCallback**（handleToolCalls 中的第二次请求，约第 195-220 行）：同样在 `onError` 方法之前添加：

```java
            @Override
            public void onResponseId(String responseId) {
                Log.d(TAG, "secondRequest onResponseId: " + responseId);
                mainHandler.post(() -> callback.onResponseId(responseId));
            }
```

注意第二处会覆盖第一处的 responseId，这是正确的行为——最终响应是工具调用后总结的那次。

- [ ] **Step 4: 修改 handleToolCalls 中第二次 ChatRequest 构建**

在 `handleToolCalls` 方法中找到第二次构建 `ChatRequest`（约第 183-192 行）。当前：

```java
        ChatRequest request = new ChatRequest(
            "doubao-seed-2-0-pro-260215",
            "根据已执行的工具调用结果，向用户汇报。",
            conversation,
            null,
            webSearch,
            true,
            false
        );
```

**不必修改**——第二轮请求是工具调用总结，`instructions` 用于指示模型汇报结果，这是合理的用法。`conversation` 中已包含完整的上下文（assistant 消息 + function_call + function_call_output），无需 `previous_response_id`。

- [ ] **Step 5: 编译验证**

```bash
.\gradlew.bat assembleRelease
```
预期：BUILD SUCCESSFUL

---

### Task 9: ChatViewModel.java — 管理 lastResponseId 缓存与透传

**Files:**
- Modify: `app/src/main/java/com/example/carchat/ui/chat/ChatViewModel.java`

- [ ] **Step 1: 添加 lastResponseId 缓存字段**

在现有字段声明区域（约第 31-42 行）添加：

```java
    private final Map<String, String> sessionLastResponseIds = new HashMap<>();
```

导入 `java.util.HashMap;` 和 `java.util.Map;`（如果还没有）。

- [ ] **Step 2: 在 setCurrentSession 中加载 lastResponseId**

在 `setCurrentSession(String sessionId, String title)` 方法末尾（第 83-87 行 `loadMessagesInternal(0)` 之后），添加异步加载：

```java
        // 异步加载上次响应的 ID
        chatRepository.getSessionLastResponseId(sessionId, lastId -> {
            if (lastId != null) {
                sessionLastResponseIds.put(sessionId, lastId);
            }
        });
```

- [ ] **Step 3: 修改 sendMessage 中 functionCallUseCase.execute() 调用**

修改两处调用，传入 `sessionLastResponseIds.get(sid)`。

**对于 `sendText` 和 `sendImage` 调用的 `functionCallUseCase.execute`**（约第 163 行），找到：

```java
        functionCallUseCase.execute(sid, trimmed, contentType, webSearchEnabled,
            new FunctionCallUseCase.FunctionCallCallback() {
```

改为：

```java
        String prevRespId = sessionLastResponseIds.get(sid);
        functionCallUseCase.execute(sid, prevRespId, trimmed, contentType, webSearchEnabled,
            new FunctionCallUseCase.FunctionCallCallback() {
```

- [ ] **Step 4: 在 FunctionCallCallback 匿名类中实现 onResponseId**

在 `FunctionCallUseCase.FunctionCallCallback` 匿名类中，添加 `onResponseId` 实现。在 `onError` 方法后面添加（约第 251 行 `}` 之前）：

```java
                @Override
                public void onResponseId(String responseId) {
                    String sid = currentSessionId.getValue();
                    if (sid != null && responseId != null) {
                        sessionLastResponseIds.put(sid, responseId);
                        chatRepository.saveSessionLastResponseId(sid, responseId);
                    }
                }
```

- [ ] **Step 5: 编译验证**

```bash
.\gradlew.bat assembleRelease
```
预期：BUILD SUCCESSFUL

---

### Task 10: 最终编译验证

- [ ] **Step 1: 清理并完整构建**

```bash
.\gradlew.bat clean assembleRelease
```
预期：BUILD SUCCESSFUL

如果编译失败：
- 检查所有 import 是否正确
- 检查构造器参数顺序是否匹配
- 检查 `SendMessageUseCase` 接口变更后是否有其他调用方未更新
