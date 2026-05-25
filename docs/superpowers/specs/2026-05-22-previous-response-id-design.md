# previous_response_id 多轮对话设计

## 目标

利用 Responses API 的 `previous_response_id` 参数实现多轮对话上下文管理，替代当前在每次请求中手动组装全部历史消息的方式。

## 原理

Responses API 的 `previous_response_id` 字段接受上一次响应的 `id`，服务端自动拼接历史上下文：

```
轮1: POST {"input": [...]}                           → resp.id = "resp_1"
轮2: POST {"previous_response_id": "resp_1", ...}    → API 自动带轮1上下文
轮3: POST {"previous_response_id": "resp_2", ...}    → API 自动带轮1+轮2上下文
```

`instructions` 字段不会被 `previous_response_id` 继承，因此 system prompt 改为通过 `input[0]` 的 `role: "system"` 消息传递。

## 数据流

```
首轮（无 previous_response_id）:
  input = [{role:"system", content:systemPrompt}, {role:"user", content:用户消息}]
  → API 返回 response.id
  → 保存到 sessions.last_response_id

后续轮次:
  input = [{role:"user", content:新用户消息}]
  previous_response_id = 上次保存的 response.id
  → API 自动带入 system 消息 + 全部历史
```

## 改动清单

| # | 文件 | 改动 | 类型 |
|---|---|---|---|
| 1 | `ChatRequest.java` | 加 `previous_response_id` 字段；新构造器（去掉 instructions 参数） | 改 |
| 2 | `ArkApiService.java` | `StreamCallback` 加 `default void onResponseId()`；`response.created` 事件中解析 `response.id` | 改 |
| 3 | `SessionEntity.java` | 加 `lastResponseId` 字段 | 改 |
| 4 | `SessionDao.java` | 加 `updateLastResponseId()` + `getLastResponseId()` 查询 | 改 |
| 5 | `AppDatabase.java` | v2→v3 migration：ALTER TABLE sessions ADD COLUMN last_response_id TEXT | 改 |
| 6 | `ChatRepository.java` | 新增 `saveSessionLastResponseId()` / `getSessionLastResponseId()`；sendMessage 加 previousResponseId 参数；首轮拼 system+user、后续只拼 user；onResponseId 回调写 DB | 改 |
| 7 | `ChatViewModel.java` | 内存 Map 缓存 lastResponseId；切会话时加载；实现 onResponseId → 缓存 + DB 双写 | 改 |
| 8 | `FunctionCallUseCase.java` | execute() 加 previousResponseId 参数；FunctionCallCallback 加 onResponseId；首轮 system prompt 从 instructions 移到 input；onResponseId 在最终响应回调 | 改 |

## 详细设计

### 1. ChatRequest.java

- 新增字段 `@SerializedName("previous_response_id") private String previousResponseId;`
- 构造器签名：`(model, input, toolsJson, webSearch, stream, previousResponseId, disableThinking)`
- 移除 `instructions` 参数

### 2. ArkApiService.java

- `StreamCallback` 接口新增：`default void onResponseId(String responseId) {}`
- `response.created` 事件解析（格式见下）：
  ```json
  {"type":"response.created","response":{"id":"resp_xxx",...},"sequence_number":0}
  ```
- 从 `obj.getAsJsonObject("response").get("id")` 提取并回调

### 3. SessionEntity.java

新增字段：
```java
@ColumnInfo(name = "last_response_id")
private String lastResponseId;
```
含 getter/setter。

### 4. SessionDao.java

```java
@Query("UPDATE sessions SET last_response_id = :responseId WHERE id = :sessionId")
void updateLastResponseId(String sessionId, String responseId);

@Query("SELECT last_response_id FROM sessions WHERE id = :sessionId")
String getLastResponseId(String sessionId);
```

### 5. AppDatabase.java

版本 2 → 3，migration：
```sql
ALTER TABLE sessions ADD COLUMN last_response_id TEXT
```

### 6. ChatRepository.java

新增两个辅助方法：

```java
public void saveSessionLastResponseId(String sessionId, String responseId) {
    executor.execute(() -> sessionDao.updateLastResponseId(sessionId, responseId));
}

public void getSessionLastResponseId(String sessionId, Consumer<String> callback) {
    executor.execute(() -> {
        String id = sessionDao.getLastResponseId(sessionId);
        mainHandler.post(() -> callback.accept(id));
    });
}
```

`sendMessage()` 签名增加 `String previousResponseId`：

```java
public void sendMessage(String sessionId, String previousResponseId,
                        String userText, String contentType,
                        boolean webSearch, SendMessageUseCase.SendCallback callback)
```

消息拼装逻辑：
- `previousResponseId == null`：`input = [{system}, {user}]`
- `previousResponseId != null`：`input = [{user}]`，ChatRequest 传入 previousResponseId

StreamCallback 中 `onResponseId` → `sessionDao.updateLastResponseId(sessionId, responseId)`。

### 7. ChatViewModel.java

- 新增 `Map<String, String> sessionLastResponseIds` 内存缓存
- `setCurrentSession()` 中通过 `chatRepository.getSessionLastResponseId()` 异步加载 lastResponseId，写入缓存
- `sendMessage()` 中传入 `sessionLastResponseIds.get(sid)` 给 `functionCallUseCase.execute()`
- 实现 `FunctionCallCallback.onResponseId()`：更新 `sessionLastResponseIds` 缓存 + 调用 `chatRepository.saveSessionLastResponseId()` 持久化

### 8. FunctionCallUseCase.java

`execute()` 签名增加 `String previousResponseId` 参数。

`FunctionCallCallback` 接口新增：
```java
default void onResponseId(String responseId) {}
```

消息构建改动：
- 首轮（previousResponseId == null）：`input = [{system, content:systemPrompt}, {user}]`
- 后续（previousResponseId != null）：`input = [{user}]`，设置 `previous_response_id`
- 移除 `instructions` 中的 system prompt（首轮改为 input 中的 system 角色消息）

`response.created` 事件 → 调用 `callback.onResponseId(responseId)`。**注意**：如果触发工具调用，会发起第二轮请求，最终保存的是第二轮请求的 responseId，因为 `onResponseId` 的赋值以最后一次调用为准。

## SSE response.created 事件格式

```json
{
  "type": "response.created",
  "response": {
    "id": "resp_021764229578658fe9a0f6cb2cc6c828e7a59adbdb971872aee70",
    "created_at": 1764229579,
    "model": "doubao-seed-1-6-251015",
    "object": "response"
  },
  "sequence_number": 0
}
```

## 边界情况

- **新会话**：previousResponseId 为 null，input 包含 system prompt
- **App 重启**：lastResponseId 从 DB 恢复，上下文不丢失
- **切换会话**：重新从 DB 加载对应会话的 lastResponseId
- **删除会话**：Session 删除时 lastResponseId 随记录一起删除
