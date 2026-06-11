# 视频搜索卡片前增加文本回复 实现计划

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task.

**Goal:** 视频搜索卡片前插入文本回复"已为您找到以下视频结果"并触发TTS播报

**Architecture:** 在 ChatViewModel 和 FloatingChatViewModel 的两条视频搜索链路中，插入文本消息 + 设置 mLastAssistantText 触发 TTS

**Tech Stack:** Java, Android LiveData, TTS (voicekit)

---

### Task 1: 修改 ChatViewModel 两条视频搜索链路

**Files:**
- Modify: `app/src/main/java/com/example/carchat/ui/chat/ChatViewModel.java`

- [ ] **Step 1: 修改 `addVideoSearchMessage()` (约第75行)**

在用户消息和 video_search 卡片之间插入一条 assistant text 消息，并触发 TTS。

找到：
```java
        chatRepository.saveMessageSync(userMsg);
        Message videoCard = new Message(
```

替换为：
```java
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
```

相应调整 videoCard 时间戳为 `userCreatedAt + 2`。

- [ ] **Step 2: 修改 `onVideoSearch` 回调 (约第408行)**

在删除 streaming 消息后、插入 video_search 卡片前，插入文本消息 + 触发 TTS。

找到：
```java
                    /* 插入视频搜索卡片消息 */
                    Message card = new Message(
```

替换为：
```java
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
```

- [ ] **Step 3: 提交**

```bash
git add app/src/main/java/com/example/carchat/ui/chat/ChatViewModel.java
git commit -m "ChatViewModel：视频搜索卡片前插入文本回复+TTS播报"
```

---

### Task 2: 修改 FloatingChatViewModel 同样逻辑

**Files:**
- Modify: `app/src/main/java/com/example/carchat/ui/floatpanel/FloatingChatViewModel.java`

- [ ] **Step 1: 找到并修改本地关键词匹配链路**

阅读文件，找到与 `addVideoSearchMessage` 类似的逻辑（本地关键词检测后创建 video_search 消息处），在卡片前插入文本消息并触发 TTS。如果浮窗 ViewModel 没有 mLastAssistantText，只需插入文本消息即可（TTS 可能只在主聊触发）。

- [ ] **Step 2: 找到并修改 `onVideoSearch` 回调**

同 ChatViewModel 逻辑，在 video_search 卡片前插入文本消息。

- [ ] **Step 3: 提交**

```bash
git add app/src/main/java/com/example/carchat/ui/floatpanel/FloatingChatViewModel.java
git commit -m "FloatingChatViewModel：视频搜索卡片前插入文本回复"
```

---

### Task 3: 编译验证

- [ ] **Step 1: 编译**

```bash
.\gradlew.bat assembleRelease
```

Expected: BUILD SUCCESSFUL

- [ ] **Step 2: 如有编译错误，修复并提交**

```bash
git add -A
git commit -m "编译修复"
```
