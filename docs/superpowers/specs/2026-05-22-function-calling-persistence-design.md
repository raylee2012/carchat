# Function Calling 消息持久化设计

日期：2026-05-22

## 背景

Function Calling 流程（用户消息 → API 返回 tool_calls → 确认卡片 → 工具执行 → 二次请求 → 最终回复）中的消息完全在内存中，未持久化到 Room 数据库。切换会话后历史丢失。

## 目标

1. 保存用户消息 + 助手最终回复到 Room
2. 首次聊天时自动更新会话标题（截断首条消息 ≤20字）
3. 持久化不阻塞 UI，不在主线程写 DB

## 保存策略

| 消息类型 | contentType | 保存 | 理由 |
|---------|------------|------|------|
| 用户消息 | text / image | ✅ | 会话历史基础 |
| 助手最终回复 | text | ✅ | 用户看到的答案 |
| tool_plan 确认卡片 | tool_plan | ❌ | 交互 UI，非对话内容 |
| 模型推理/思考文本 | text（流式） | ❌ | 已在 onComplete 时丢弃，仅保留最终汇总 |
| 流式占位消息 | text（streaming） | ❌ | RecyclerView 临时占位，onComplete 后替换 |
| typing 指示器 | typing | ❌ | UI 动画占位 |

## 实现方案

### 位置

在 `ChatViewModel` 的现有流程中加 DB 写调用，不修改 `FunctionCallUseCase` 和旧路径 `SendMessageUseCase`。

### ChatRepository 新增方法

**1. saveMessageSync(Message)**
```java
void saveMessageSync(Message domainMessage)
```
- 转换 domain `Message` → `MessageEntity`（setter 逐字段拷贝）
- `messageDao.insertMessage()`，REPLACE 策略
- 在 `executor` 后台线程执行

**2. updateSessionTitle(String sessionId, String userText)**
```java
void updateSessionTitle(String sessionId, String userText)
```
- 仅在标题为空/"新对话"时更新
- 截断用户消息 ≤20 字作为新标题
- **关键**：使用 `@Query("UPDATE sessions SET title=...")` 直接 SQL，而非 `@Update`
  - `@Update` 会触发 Room 的 InvalidationTracker → `getAllSessions()` LiveData 刷新 → Drawer 重建 → Navigation 循环重建 Activity

### ChatViewModel 调用点

| 位置 | 调用 | 说明 |
|------|------|------|
| `sendMessage()` L181 | `chatRepository.saveMessageSync(userMsg)` | 用户消息持久化 |
| `sendMessage()` L182 | `chatRepository.updateSessionTitle(sid, trimmed)` | 首次聊天更新标题 |
| `onComplete()` streaming 分支 L229 | `chatRepository.saveMessageSync(fullMessage)` | 助手回复持久化（streaming placeholder 替换路径） |
| `onComplete()` fallback 分支 L245 | `chatRepository.saveMessageSync(fullMessage)` | 助手回复持久化（无 streaming 的降级路径） |

### 数据流

```
用户输入 → ViewModel 创建 userMsg
  ├─ messages.setValue(updated)      // UI 更新
  ├─ chatRepository.saveMessageSync() // DB 持久化
  └─ chatRepository.updateSessionTitle() // 更新会话标题（直接 SQL）
     → functionCallUseCase.execute()
        → SSE 流式 → onStreamContent() → handleStreamContent() 创建 streaming placeholder
        → onToolPlan → tool_plan 消息（跳过 DB 写）
           → 用户确认 → handleToolCalls() → 二次请求 → onComplete(finalMessage)
              ├─ messages.setValue()        // UI 更新
              └─ chatRepository.saveMessageSync() // DB 持久化
```

## 影响范围

| 文件 | 改动 |
|------|------|
| `ChatViewModel.java` | `sendMessage()` 加 saveMessageSync + updateSessionTitle；`onComplete()` 两个分支各加 saveMessageSync |
| `ChatRepository.java` | 新增 `saveMessageSync(Message)` + `updateSessionTitle(String, String)` |
| `SessionDao.java` | 新增 `updateSessionTitleDirect()` @Query 方法（绕过 LiveData 失效） |
| `Message.java` | 新增 `decisionConsumer` transient 字段（配合 ToolPlanViewHolder 使用） |

## 踩坑记录

| 问题 | 根因 | 修复 |
|------|------|------|
| 助手回复未持久化 | `onComplete` 有 streaming/failback 两条路径，只加了 fallback 的 save | 两条路径都加 |
| Activity 连续重建 4 次 | `updateSessionTitle` 用 `@Update` 触发 LiveData → Drawer → Navigation 循环 | 改用 `@Query` 直接 SQL |
| 会话列表标题不更新 | 同上 | 同上 |

## 不做什么

- 不修改 `FunctionCallUseCase`
- 不修改旧路径 `SendMessageUseCase` / `ChatRepository.sendMessage()`
- 不新增数据库列或 migration
- 不保存 tool_plan、reasoning、streaming placeholder
