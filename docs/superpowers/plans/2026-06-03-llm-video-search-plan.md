# LLM 视频搜索实现计划

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Enable LLM-driven video search via streamed `[VIDEO_SEARCH:keyword]` marker detection.

**Architecture:** Add cancel capability to ArkApiService SSE stream. Add marker buffer/parse logic + new `onVideoSearch` callback in FunctionCallUseCase. Consume the callback in both ChatViewModel and FloatingChatViewModel to insert video_search card. Append video search rules to buildSystemPrompt().

**Tech Stack:** Java (Android), OkHttp SSE, Room, Mockito (tests)

---

### Task 1: ArkApiService — Cancel SSE Stream

**Files:**
- Modify: `app/src/main/java/com/example/carchat/data/remote/ArkApiService.java`

- [ ] **Step 1: Add `currentEventSource` and `streamCancelled` fields**

Add after `private final Gson gson`:
```java
/* 当前 SSE EventSource 引用，用于取消流 */
private okhttp3.sse.EventSource currentEventSource;
/* 主动取消标记：防止取消 SSE 时 onFailure 触发错误回调 */
private volatile boolean streamCancelled;
```

Add import (check existing imports — should be fine since EventSource already imported via okhttp3.sse.EventSourceListener usage).

- [ ] **Step 2: Store EventSource from factory.newEventSource()**

In `streamChat()`, change:
```java
factory.newEventSource(httpRequest, new EventSourceListener() { ... });
```
to:
```java
currentEventSource = factory.newEventSource(httpRequest, new EventSourceListener() { ... });
```

- [ ] **Step 3: Guard onFailure against cancellation**

In `EventSourceListener.onFailure()`, add at the very start:
```java
/* 主动取消时不触发错误回调给上层 */
if (streamCancelled) {
    currentEventSource = null;
    return;
}
```

In `onClosed()`:
```java
currentEventSource = null;
```

In `emitToolCallsAndComplete()` (before or after callback.onComplete()):
```java
currentEventSource = null;
```

- [ ] **Step 4: Add `cancelCurrentStream()` method**

After `setApiKey()` method:
```java
/* 取消当前 SSE 流 */
public void cancelCurrentStream() {
    if (currentEventSource != null) {
        streamCancelled = true;  // 先标记再取消，防止 onFailure 传播错误
        ((okhttp3.sse.RealEventSource) currentEventSource).cancel();
        currentEventSource = null;
    }
}
```

- [ ] **Step 5: Verify no regressions**

Run: `.\gradlew.bat :app:compileReleaseJavaWithJavac`
Expected: BUILD SUCCESSFUL

---

### Task 2: FunctionCallUseCase — Video Search Detection + Callback + System Prompt

**Files:**
- Modify: `app/src/main/java/com/example/carchat/domain/usecase/FunctionCallUseCase.java`

- [ ] **Step 1: Add `onVideoSearch` to `FunctionCallCallback` interface**

Add to the `FunctionCallCallback` interface (after `onResponseId` default method):
```java
/* 视频搜索标记被 LLM 触发时回调 */
default void onVideoSearch(String keyword) {}
```

- [ ] **Step 2: Add buffer fields and import Pattern/Matcher**

After `private final MainThreadPoster mainThreadPoster;`:
```java
/* 视频搜索标记缓冲：累积 SSE delta 直到匹配完整 [VIDEO_SEARCH:关键词] */
private final StringBuilder videoSearchBuffer = new StringBuilder();
/* 是否进入标记缓冲模式（首个 delta 以 '[' 开头） */
private boolean videoSearchMode = false;
```

Add imports at top (after existing `import java.util.Map`):
```java
import java.util.regex.Matcher;
import java.util.regex.Pattern;
```

- [ ] **Step 3: Add `tryParseVideoSearch()` method to parse marker from buffer**

After `buildSystemPrompt()` method:
```java
/* 从缓冲中提取视频搜索关键词，返回 null 表示未匹配 */
private String tryParseVideoSearch(String buffer) {
    Pattern p = Pattern.compile(
        "\\[VIDEO_SEARCH:([^\\]]+)\\]", Pattern.CASE_INSENSITIVE);
    Matcher m = p.matcher(buffer);
    if (m.find()) {
        String keyword = m.group(1).trim(); // 提取关键词并去除首尾空格
        if (keyword.isEmpty()) return null;  // 空关键词视为无效
        if (keyword.length() > 30) keyword = keyword.substring(0, 30); // 截断超长关键词
        return keyword;
    }
    return null;
}
```

- [ ] **Step 4: Modify `onStreamContent()` in the main request `StreamCallback` (line 107-111)**

Replace the existing `onStreamContent` (lines 107-111):
```java
@Override
public void onStreamContent(String delta) {
    Log.d(TAG, "onStreamContent: delta=" + delta);
    contentBuilder.append(delta);
    mainThreadPoster.post(() -> callback.onStreamContent(delta));
}
```
with:
```java
@Override
public void onStreamContent(String delta) {
    Log.d(TAG, "onStreamContent: delta=" + delta);
    if (!videoSearchMode) {
        /* 未进入缓冲模式，检查首个字符是否为 '[' */
        if (delta.startsWith("[")) {
            /* 进入标记缓冲模式，将 delta 加入缓冲 */
            videoSearchMode = true;
            videoSearchBuffer.setLength(0);
            videoSearchBuffer.append(delta);
            String keyword = tryParseVideoSearch(videoSearchBuffer.toString());
            if (keyword != null) {
                /* 提取关键词成功，取消流并触发视频搜索回调 */
                Log.d(TAG, "onStreamContent: videoSearch detected, cancelStream");
                apiService.cancelCurrentStream();
                String finalKeyword = keyword;
                mainThreadPoster.post(() -> callback.onVideoSearch(finalKeyword));
                return;
            }
            if (videoSearchBuffer.length() >= 200) {
                /* 缓冲超限未匹配到标记，回退为普通文本 */
                Log.d(TAG, "onStreamContent: buffer exceeds 200, fallback to text");
                videoSearchMode = false;
                String fullText = videoSearchBuffer.toString();
                contentBuilder.append(fullText);
                mainThreadPoster.post(() -> callback.onStreamContent(fullText));
                return;
            }
            /* 未匹配、未超限，继续等待更多 delta */
            return;
        }
        /* 首位不是 '['，正常流式渲染 */
        contentBuilder.append(delta);
        mainThreadPoster.post(() -> callback.onStreamContent(delta));
    } else {
        /* 已在缓冲模式，追加 delta */
        videoSearchBuffer.append(delta);
        String keyword = tryParseVideoSearch(videoSearchBuffer.toString());
        if (keyword != null) {
            /* 标记完整，取消流并触发视频搜索 */
            Log.d(TAG, "onStreamContent: videoSearch detected in buffer");
            apiService.cancelCurrentStream();
            String finalKeyword = keyword;
            mainThreadPoster.post(() -> callback.onVideoSearch(finalKeyword));
            return;
        }
        if (videoSearchBuffer.length() >= 200) {
            /* 缓冲超限，回退为普通文本 */
            Log.d(TAG, "onStreamContent: buffer exceeds 200, fallback to text");
            videoSearchMode = false;
            String fullText = videoSearchBuffer.toString();
            contentBuilder.append(fullText);
            mainThreadPoster.post(() -> callback.onStreamContent(fullText));
            return;
        }
        /* 未匹配、未超限，继续等待 */
    }
}
```

- [ ] **Step 5: Handle `onComplete()` when buffer has pending text but stream ended**

In `onComplete()` (line 120), add after the `if (pendingToolCalls != null ...)` block and before creating the finalMsg:

At the start of `onComplete()` body (before line 122 `if (pendingToolCalls...`):
```java
/* 如果流结束时缓冲中还有未决文字（标记未完全发出或超限未触发），作为普通文本提交 */
if (videoSearchMode && videoSearchBuffer.length() > 0) {
    videoSearchMode = false;
    String bufferContent = videoSearchBuffer.toString();
    contentBuilder.append(bufferContent);
    /* 检查是否为不完整的 [VIDEO_SEARCH 前缀 */
    String keyword = tryParseVideoSearch(bufferContent);
    if (keyword != null) {
        mainThreadPoster.post(() -> callback.onVideoSearch(keyword));
        return;  // 不再走 onComplete，卡片已替代
    }
    /* 不是标记，则缓冲内容将作为 finalMsg 的一部分发送 */
}
```

- [ ] **Step 6: Append video search rules to `buildSystemPrompt()`**

At the end of `buildSystemPrompt()`, before `return sb.toString();`:
```java
sb.append("\n");
sb.append("【视频搜索规则】\n");
sb.append("当用户的问题更适合通过短视频教学来解决时（如车辆故障、操作教程、维修技巧），\n");
sb.append("不要输出任何文字回答，只输出一行标记：\n");
sb.append("[VIDEO_SEARCH:关键词]\n");
sb.append("要求：\n");
sb.append("1. 关键词必须简洁、精准，控制在15个字以内\n");
sb.append("2. 不要输出"好的"、"帮你搜一下"等任何开场白或解释文字\n");
sb.append("3. 如果用户的问题是需要文字知识解答的，正常回答即可，不输出标记\n");
```

- [ ] **Step 7: Compile to verify**

Run: `.\gradlew.bat :app:compileReleaseJavaWithJavac`
Expected: BUILD SUCCESSFUL

---

### Task 3: ChatViewModel — `onVideoSearch` Callback

**Files:**
- Modify: `app/src/main/java/com/example/carchat/ui/chat/ChatViewModel.java`

- [ ] **Step 1: Find the `sendMessage()` method's `FunctionCallCallback` anonymous class**

Read `ChatViewModel.java` around lines 260-340 to locate the `FunctionCallCallback` implementation in `sendMessage()`.

- [ ] **Step 2: Add `onVideoSearch` override**

Add a new method override inside the `FunctionCallCallback` anonymous class (after `onResponseId`):
```java
@Override
public void onVideoSearch(String keyword) {
    /* 视频搜索标记触发：删除当前 streaming 消息，插入视频搜索卡片 */
    List<Message> currentList = new ArrayList<>(mMessages.getValue());
    for (int i = currentList.size() - 1; i >= 0; i--) {
        Message msg = currentList.get(i);
        if ("typing".equals(msg.getContentType()) || msg.isStreaming()) {
            currentList.remove(i);
            break;
        }
    }
    /* 插入视频搜索卡片消息 */
    Message card = new Message(
        java.util.UUID.randomUUID().toString(),
        sid, "assistant", "video_search", keyword, null,
        System.currentTimeMillis()
    );
    currentList.add(card);
    mMessages.setValue(currentList);
    mIsLoading.setValue(false);
}
```

Make sure the imports include `java.util.List` and `com.example.carchat.domain.model.Message` (already present).

- [ ] **Step 3: Compile to verify**

Run: `.\gradlew.bat :app:compileReleaseJavaWithJavac`
Expected: BUILD SUCCESSFUL

---

### Task 4: FloatingChatViewModel — `onVideoSearch` Callback

**Files:**
- Modify: `app/src/main/java/com/example/carchat/ui/floatpanel/FloatingChatViewModel.java`

- [ ] **Step 1: Find `sendText()` method's `FunctionCallCallback` anonymous class (line 117)**

Read `FloatingChatViewModel.java` around lines 117-217 to locate the `FunctionCallCallback` implementation.

- [ ] **Step 2: Add `onVideoSearch` override**

After `onResponseId` (line 215), add:
```java
@Override
public void onVideoSearch(String keyword) {
    /* 视频搜索标记触发：删除 typing 消息，插入视频搜索卡片 */
    List<Message> currentList = new ArrayList<>(messages.getValue());
    for (int i = currentList.size() - 1; i >= 0; i--) {
        if ("typing".equals(currentList.get(i).getContentType())) {
            currentList.remove(i);
            break;
        }
    }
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
    /* 不触发 TTS */
}
```

- [ ] **Step 3: Compile to verify**

Run: `.\gradlew.bat :app:compileReleaseJavaWithJavac`
Expected: BUILD SUCCESSFUL

---

### Task 5: Unit Tests for Video Search Parsing

**Files:**
- Modify: `app/src/test/java/com/example/carchat/domain/usecase/FunctionCallUseCaseTest.java`

- [ ] **Step 1: Add test for video search marker detection via StreamCallback**

Add these test methods before `toolResultRound_instructsModelToSummarizeWithoutMoreTools` (or after it):

```java
@Test
public void onStreamContentStartsWithBracket_entersBufferMode() {
    /* 首个 delta 以 '[' 开头应进入缓冲模式，不回调 onStreamContent */
    AtomicInteger streamCount = new AtomicInteger();
    doAnswer(invocation -> {
        ArkApiService.StreamCallback streamCallback = invocation.getArgument(1);
        streamCallback.onStreamContent("[");
        streamCallback.onStreamContent("VIDEO_SEARCH:暖风不制热]");
        streamCallback.onComplete();
        return null;
    }).when(apiService).streamChat(any(ChatRequest.class), any(ArkApiService.StreamCallback.class));

    useCase.execute("session-1", null, "我的车子怎么不制热啊", "text", false, callback);

    /* 应触发 onVideoSearch，不应触发 onStreamContent */
    verify(callback, never()).onStreamContent(anyString());
    verify(callback).onVideoSearch("暖风不制热");
}

@Test
public void onStreamContentNotStartingWithBracket_normalStream() {
    /* delta 不以 '[' 开头应正常流式渲染 */
    doAnswer(invocation -> {
        ArkApiService.StreamCallback streamCallback = invocation.getArgument(1);
        streamCallback.onStreamContent("这");
        streamCallback.onStreamContent("是");
        streamCallback.onStreamContent("正常回答");
        streamCallback.onComplete();
        return null;
    }).when(apiService).streamChat(any(ChatRequest.class), any(ArkApiService.StreamCallback.class));

    useCase.execute("session-1", null, "今天天气怎么样", "text", false, callback);

    verify(callback, times(3)).onStreamContent(anyString());
    verify(callback, never()).onVideoSearch(anyString());
}

@Test
public void onStreamContent_emptyKeyword_fallbackToText() {
    /* 空关键词 [VIDEO_SEARCH:] 应回退为普通文本 */
    AtomicInteger streamCount = new AtomicInteger();
    doAnswer(invocation -> {
        ArkApiService.StreamCallback streamCallback = invocation.getArgument(1);
        streamCallback.onStreamContent("[VIDEO_SEARCH:]");
        streamCallback.onComplete();
        return null;
    }).when(apiService).streamChat(any(ChatRequest.class), any(ArkApiService.StreamCallback.class));

    useCase.execute("session-1", null, "搜索视频", "text", false, callback);

    /* 空关键词应回退，标记内容应作为文本发出 */
    verify(callback, never()).onVideoSearch(anyString());
}

@Test
public void onStreamContent_exceeds200Chars_releaseBuffer() {
    /* 缓冲超 200 字符且未闭合标记应释放为文字 */
    doAnswer(invocation -> {
        ArkApiService.StreamCallback streamCallback = invocation.getArgument(1);
        /* 发送 20 个 "AAAAAAAAAA" = 200 字符的未闭合标记 */
        String longPrefix = "[";
        for (int i = 0; i < 19; i++) {
            longPrefix += "AAAAAAAAAA";
        }
        streamCallback.onStreamContent(longPrefix);
        streamCallback.onStreamContent("BBBBBBBBBB"); // 再发 10 个 = 210 字符
        streamCallback.onComplete();
        return null;
    }).when(apiService).streamChat(any(ChatRequest.class), any(ArkApiService.StreamCallback.class));

    useCase.execute("session-1", null, "长时间问题", "text", false, callback);

    /* 缓冲超限后应触发 onStreamContent 送出文字 */
    verify(callback, atLeastOnce()).onStreamContent(anyString());
    verify(callback, never()).onVideoSearch(anyString());
}

@Test
public void onStreamContent_caseInsensitive_marker() {
    /* 标记应不区分大小写 */
    doAnswer(invocation -> {
        ArkApiService.StreamCallback streamCallback = invocation.getArgument(1);
        streamCallback.onStreamContent("[video_search:爆胎]");
        streamCallback.onComplete();
        return null;
    }).when(apiService).streamChat(any(ChatRequest.class), any(ArkApiService.StreamCallback.class));

    useCase.execute("session-1", null, "爆胎了", "text", false, callback);

    verify(callback).onVideoSearch("爆胎");
}

@Test
public void onStreamContent_maxKeywordLength_truncated() {
    /* 超过 30 字的关键词应被截断 */
    String longKeyword = "这是一段非常长的视频搜索关键词已经超过三十个字的限制";
    doAnswer(invocation -> {
        ArkApiService.StreamCallback streamCallback = invocation.getArgument(1);
        streamCallback.onStreamContent("[VIDEO_SEARCH:" + longKeyword + "]");
        streamCallback.onComplete();
        return null;
    }).when(apiService).streamChat(any(ChatRequest.class), any(ArkApiService.StreamCallback.class));

    useCase.execute("session-1", null, "大问题", "text", false, callback);

    ArgumentCaptor<String> keywordCaptor = ArgumentCaptor.forClass(String.class);
    verify(callback).onVideoSearch(keywordCaptor.capture());
    String captured = keywordCaptor.getValue();
    assertTrue(captured.length() <= 30);
}
```

- [ ] **Step 2: Run tests to verify they pass**

Run: `.\gradlew.bat :app:testReleaseUnitTest --tests "com.example.carchat.domain.usecase.FunctionCallUseCaseTest" --no-daemon`
Expected: 6 tests pass (1 existing + 5 new)

---

### Task 6: Full Build Verification

- [ ] **Step 1: Clean and assemble release**

Run: `.\gradlew.bat clean assembleRelease --no-daemon 2>&1 | Select-String -Pattern "BUILD|FAILED|error:|Error"`

Expected: BUILD SUCCESSFUL (note: `:asr:compileReleaseKotlin` is a known pre-existing issue unrelated to this feature — if it fails, the app module itself should still compile).
Run `.\gradlew.bat :app:assembleRelease --no-daemon 2>&1 | Select-String -Pattern "BUILD|FAILED|error:|Error"` for app-only verification.
