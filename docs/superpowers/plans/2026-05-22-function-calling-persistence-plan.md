# Function Calling 消息持久化 实施计划

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 将 Function Calling 流程中的用户消息和助手最终回复持久化到 Room 数据库

**Architecture:** ChatViewModel 在 `sendMessage()` 和 `onComplete()` 中调用 ChatRepository 的新方法 `saveMessageSync()`，该方法将 domain Message 转换为 MessageEntity 后写入 DB

**Tech Stack:** Java, Room, Gson, LiveData, Android 12+

---

### Task 1: ChatRepository 新增 saveMessageSync 方法

**Files:** Modify `app/src/main/java/com/example/carchat/data/repository/ChatRepository.java`

- [ ] **Step 1: 添加 saveMessageSync 方法**

在 `ChatRepository` 类中添加以下方法（放在现有 `sendMessage` 方法之后）：

```java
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
```

需要新增 import：
```java
import com.example.carchat.domain.model.Message;
```

- [ ] **Step 2: 编译验证**

```bash
.\gradlew.bat assembleRelease
```

预期：BUILD SUCCESSFUL

- [ ] **Step 3: 提交**

```bash
git add app/src/main/java/com/example/carchat/data/repository/ChatRepository.java
git commit -m "feat: ChatRepository 新增 saveMessageSync 方法，支持 domain Message 持久化"
```

---

### Task 2: ChatViewModel 调用 saveMessageSync

**Files:** Modify `app/src/main/java/com/example/carchat/ui/chat/ChatViewModel.java`

- [ ] **Step 1: 在 sendMessage 中持久化用户消息**

找到 `sendMessage()` 方法中用户消息添加到列表后的位置（约 line 180），在 `current.add(userMsg)` 之后、`current.add(typingMsg)` 之前添加：

```java
chatRepository.saveMessage(userMsg);
```

完整上下文：
```java
// Add user message to local list
List<Message> current = new ArrayList<>(messages.getValue());
Message userMsg = new Message(
    java.util.UUID.randomUUID().toString(),
    sid, "user", contentType, trimmed, null,
    System.currentTimeMillis()
);
current.add(userMsg);
chatRepository.saveMessage(userMsg);  // <-- 新增

// Add typing indicator placeholder
Message typingMsg = new Message(...);
```

- [ ] **Step 2: 在 onComplete 中持久化助手最终回复**

找到 `onComplete(Message fullMessage)` 回调中设置 `isLoading.setValue(false)` 之前的位置（约 line 233），添加：

```java
chatRepository.saveMessage(fullMessage);
```

完整上下文：
```java
currentList.add(fullMessage);
messages.setValue(currentList);
isLoading.setValue(false);
chatRepository.saveMessage(fullMessage);  // <-- 新增（在 isLoading=false 之后，避免阻塞 UI）
```

- [ ] **Step 3: 编译验证**

```bash
.\gradlew.bat assembleRelease
```

预期：BUILD SUCCESSFUL

- [ ] **Step 4: 提交**

```bash
git add app/src/main/java/com/example/carchat/ui/chat/ChatViewModel.java
git commit -m "feat: ChatViewModel 在用户消息和助手回复时调用 saveMessageSync 持久化"
```

---

### 设计约束

- `saveMessageSync` 使用 `executor.execute()` 在后台线程执行 DB 写，不阻塞主线程
- `MessageEntity` 构造函数已在 `@Ignore` 标注的无参构造中生成 UUID，setter 可覆盖
- `insertMessage` 使用 `REPLACE` 冲突策略，重复 ID 会覆盖旧记录
- 不修改旧路径 `ChatRepository.sendMessage()` 和 `SendMessageUseCase`
