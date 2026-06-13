# Reasoning Display Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 在主聊天和悬浮窗中展示大模型返回的 reasoning summary / 思考摘要，并保证它与最终回复分区显示、只在内存中存在、不会被 TTS 播报。

**Architecture:** 网络层把 `response.reasoning_summary_text.delta` 和 `response.output_text.delta` 分流；Repository / UseCase / ViewModel 增加 `onReasoningContent` 透传；`Message` 增加 transient 思考字段；共用 `MessageAdapter` 在助手文本气泡内渲染可折叠思考区。设置页新增“显示思考过程”开关，关闭时请求 `thinking: { type: "disabled" }` 并隐藏 UI。

**Tech Stack:** Java, Android XML, RecyclerView, LiveData, Room, OkHttp SSE, Gson, JUnit, Gradle `assembleRelease`.

---

## 文件职责

- Modify: `app/src/main/java/com/example/carchat/domain/model/Message.java` — 增加思考过程的内存态字段、截断逻辑、展开/折叠和耗时状态。
- Create: `app/src/test/java/com/example/carchat/domain/model/MessageReasoningTest.java` — 验证默认状态、1000 字截断、完成后自动折叠。
- Modify: `app/src/main/java/com/example/carchat/data/local/ApiKeyManager.java` — 增加“显示思考过程”设置，默认开启。
- Modify: `app/src/main/java/com/example/carchat/ui/settings/SettingsActivity.java` — 绑定设置页开关。
- Modify: `app/src/main/res/layout/activity_settings.xml` — 新增设置项 UI。
- Modify: `app/src/main/res/values/strings.xml` — 新增中文文案。
- Modify: `app/src/main/java/com/example/carchat/data/remote/dto/ChatRequest.java` — 用 `enableReasoning` 表达 thinking 开关，关闭时 disabled，开启时请求 summary。
- Create: `app/src/test/java/com/example/carchat/data/remote/dto/ChatRequestReasoningTest.java` — 验证 ChatRequest JSON。
- Modify: `app/src/main/java/com/example/carchat/data/remote/ArkApiService.java` — SSE 分流 reasoning delta，不再混入最终回复。
- Modify: `app/src/main/java/com/example/carchat/domain/usecase/SendMessageUseCase.java` — 回调接口增加默认 `onReasoningContent`。
- Modify: `app/src/main/java/com/example/carchat/data/repository/ChatRepository.java` — 主聊天普通链路读取设置并透传 reasoning。
- Modify: `app/src/main/java/com/example/carchat/domain/usecase/FunctionCallUseCase.java` — 车控/工具链路读取设置并透传 reasoning。
- Modify: `app/src/main/java/com/example/carchat/ui/chat/ChatViewModel.java` — 主聊天更新同一条助手消息的思考区域，TTS 仍只播最终 `content`。
- Modify: `app/src/main/java/com/example/carchat/ui/floatpanel/FloatingChatViewModel.java` — 悬浮窗同步思考展示，TTS 仍只播最终 `content`。
- Modify: `app/src/main/java/com/example/carchat/ui/chat/MessageAdapter.java` — 绑定思考区标题、内容、展开/折叠。
- Modify: `app/src/main/res/layout/item_message_assistant_text.xml` — 助手气泡新增思考区域布局。

## 执行约束

- 不修改 Room Entity / DAO / 数据库版本，reasoning 不持久化。
- 不切换 `/api/v3/responses` 端点。
- 不改变视频搜索卡片、工具透明度、车控面板自动弹出和 600ms 逐项高亮逻辑。
- 完成后必须运行 `.\gradlew.bat assembleRelease`；提交前必须先让用户确认；提交信息必须中文。
- 如果完整单元测试被既有 executor 测试阻塞，以 `assembleRelease` 为最终门槛，但本计划新增的窄范围测试仍要尽量运行。

---

### Task 1: Message reasoning state

**Files:**
- Modify: `app/src/main/java/com/example/carchat/domain/model/Message.java`
- Create: `app/src/test/java/com/example/carchat/domain/model/MessageReasoningTest.java`

- [ ] **Step 1: Write failing tests**

Create `MessageReasoningTest.java`:

```java
package com.example.carchat.domain.model;

import static org.junit.Assert.*;
import org.junit.Test;

public class MessageReasoningTest {
    @Test
    public void reasoningDefaultsAreHidden() {
        Message message = new Message("1", "s1", "assistant", "text", "", null, 1L);
        assertFalse(message.hasReasoning());
        assertNull(message.getReasoningContent());
        assertFalse(message.isReasoningExpanded());
        assertFalse(message.isReasoningFinished());
    }

    @Test
    public void startReasoningShowsExpandedPlaceholder() {
        Message message = new Message("1", "s1", "assistant", "text", "", null, 1L);
        message.startReasoning(100L);
        assertTrue(message.hasReasoning());
        assertTrue(message.isReasoningExpanded());
        assertEquals("正在思考...", message.getReasoningDisplayText());
    }

    @Test
    public void appendReasoningKeepsLatest1000CharsWithPrefix() {
        Message message = new Message("1", "s1", "assistant", "text", "", null, 1L);
        message.startReasoning(100L);
        StringBuilder longText = new StringBuilder();
        for (int i = 0; i < 1100; i++) longText.append('a');
        message.appendReasoningContent(longText.toString());
        assertTrue(message.getReasoningContent().startsWith("...已省略较早的思考内容"));
        assertTrue(message.getReasoningContent().length() <= 1020);
    }

    @Test
    public void finishReasoningCollapsesAndRecordsDuration() {
        Message message = new Message("1", "s1", "assistant", "text", "", null, 1L);
        message.startReasoning(100L);
        message.finishReasoning(3600L);
        assertTrue(message.isReasoningFinished());
        assertFalse(message.isReasoningExpanded());
        assertEquals(3500L, message.getReasoningDurationMs());
        assertEquals("已思考 4 秒", message.getReasoningTitle());
    }

    @Test
    public void clearReasoningRemovesFailureUiState() {
        Message message = new Message("1", "s1", "assistant", "text", "", null, 1L);
        message.startReasoning(100L);
        message.appendReasoningContent("分析中");
        message.clearReasoning();
        assertFalse(message.hasReasoning());
        assertNull(message.getReasoningContent());
    }
}
```

- [ ] **Step 2: Run test to verify it fails**

Run: `.\gradlew.bat testDebugUnitTest --tests com.example.carchat.domain.model.MessageReasoningTest`

Expected: FAIL，原因是 `Message` 还没有 reasoning 相关方法。

- [ ] **Step 3: Add reasoning fields and methods**

In `Message.java`, add fields after `private boolean isStreaming;`:

```java
private static final int MAX_REASONING_LENGTH = 1000;
private static final String REASONING_OMITTED_PREFIX = "...已省略较早的思考内容";
private transient String reasoningContent;
private transient boolean reasoningExpanded;
private transient boolean reasoningFinished;
private transient boolean reasoningEnabled;
private transient long reasoningStartTime;
private transient long reasoningDurationMs;
```

Add methods before the final `}`:

```java
public boolean hasReasoning() { return reasoningEnabled; }
public String getReasoningContent() { return reasoningContent; }
public boolean isReasoningExpanded() { return reasoningExpanded; }
public void setReasoningExpanded(boolean reasoningExpanded) { this.reasoningExpanded = reasoningExpanded; }
public boolean isReasoningFinished() { return reasoningFinished; }
public long getReasoningStartTime() { return reasoningStartTime; }
public long getReasoningDurationMs() { return reasoningDurationMs; }

public void startReasoning(long nowMs) {
    reasoningEnabled = true;
    reasoningExpanded = true;
    reasoningFinished = false;
    reasoningStartTime = nowMs;
    reasoningDurationMs = 0L;
}

public void appendReasoningContent(String delta) {
    if (delta == null || delta.isEmpty()) return;
    reasoningEnabled = true;
    String current = reasoningContent == null ? "" : reasoningContent;
    reasoningContent = truncateReasoning(current + delta);
}

public void finishReasoning(long nowMs) {
    if (!reasoningEnabled) return;
    reasoningFinished = true;
    reasoningExpanded = false;
    if (reasoningStartTime > 0L) {
        reasoningDurationMs = Math.max(0L, nowMs - reasoningStartTime);
    }
}

public void clearReasoning() {
    reasoningContent = null;
    reasoningExpanded = false;
    reasoningFinished = false;
    reasoningEnabled = false;
    reasoningStartTime = 0L;
    reasoningDurationMs = 0L;
}

public String getReasoningDisplayText() {
    if (!reasoningEnabled) return "";
    if (reasoningContent == null || reasoningContent.isEmpty()) {
        return reasoningFinished ? "本次没有返回详细思考摘要。" : "正在思考...";
    }
    return reasoningContent;
}

public String getReasoningTitle() {
    if (!reasoningFinished) return "正在思考...";
    long seconds = Math.max(1L, Math.round(reasoningDurationMs / 1000.0));
    return "已思考 " + seconds + " 秒";
}

private String truncateReasoning(String value) {
    if (value.length() <= MAX_REASONING_LENGTH) return value;
    int keepLength = MAX_REASONING_LENGTH - REASONING_OMITTED_PREFIX.length();
    if (keepLength < 0) keepLength = MAX_REASONING_LENGTH;
    return REASONING_OMITTED_PREFIX + value.substring(value.length() - keepLength);
}
```

- [ ] **Step 4: Run test to verify it passes**

Run: `.\gradlew.bat testDebugUnitTest --tests com.example.carchat.domain.model.MessageReasoningTest`

Expected: PASS.

---

### Task 2: Reasoning display setting

**Files:**
- Modify: `app/src/main/java/com/example/carchat/data/local/ApiKeyManager.java`
- Modify: `app/src/main/java/com/example/carchat/ui/settings/SettingsActivity.java`
- Modify: `app/src/main/res/layout/activity_settings.xml`
- Modify: `app/src/main/res/values/strings.xml`

- [ ] **Step 1: Add setting methods**

In `ApiKeyManager.java`, add:

```java
private static final String KEY_REASONING_DISPLAY_ENABLED = "reasoning_display_enabled";

public static boolean isReasoningDisplayEnabled(Context context) {
    try {
        return context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_REASONING_DISPLAY_ENABLED, true);
    } catch (Exception e) {
        return true;
    }
}

public static void setReasoningDisplayEnabled(Context context, boolean enabled) {
    context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
        .edit()
        .putBoolean(KEY_REASONING_DISPLAY_ENABLED, enabled)
        .apply();
}
```

- [ ] **Step 2: Add strings**

Add to `strings.xml`:

```xml
<string name="settings_reasoning_display">显示思考过程</string>
<string name="settings_reasoning_display_desc">开启后展示模型返回的思考摘要；关闭后不请求思考内容，节省 token。</string>
```

- [ ] **Step 3: Add switch to settings layout**

In `activity_settings.xml`, add a row near reply style:

```xml
<TextView
    android:id="@+id/tv_reasoning_display_title"
    android:layout_width="0dp"
    android:layout_height="wrap_content"
    android:text="@string/settings_reasoning_display"
    android:textColor="@color/text_primary"
    android:textSize="16sp"
    app:layout_constraintEnd_toStartOf="@id/switch_reasoning_display"
    app:layout_constraintStart_toStartOf="parent"
    app:layout_constraintTop_toBottomOf="@id/spinner_reply_style" />

<TextView
    android:id="@+id/tv_reasoning_display_desc"
    android:layout_width="0dp"
    android:layout_height="wrap_content"
    android:layout_marginTop="4dp"
    android:text="@string/settings_reasoning_display_desc"
    android:textColor="@color/text_secondary"
    android:textSize="13sp"
    app:layout_constraintEnd_toStartOf="@id/switch_reasoning_display"
    app:layout_constraintStart_toStartOf="parent"
    app:layout_constraintTop_toBottomOf="@id/tv_reasoning_display_title" />

<com.google.android.material.switchmaterial.SwitchMaterial
    android:id="@+id/switch_reasoning_display"
    android:layout_width="wrap_content"
    android:layout_height="wrap_content"
    android:checked="true"
    app:layout_constraintEnd_toEndOf="parent"
    app:layout_constraintTop_toTopOf="@id/tv_reasoning_display_title" />
```

Then update the next existing block's top constraint so it points to `@id/tv_reasoning_display_desc`.

- [ ] **Step 4: Bind switch in SettingsActivity**

Add import:

```java
import com.google.android.material.switchmaterial.SwitchMaterial;
```

After reply style setup:

```java
SwitchMaterial reasoningSwitch = findViewById(R.id.switch_reasoning_display);
reasoningSwitch.setChecked(ApiKeyManager.isReasoningDisplayEnabled(this));
reasoningSwitch.setOnCheckedChangeListener((buttonView, isChecked) ->
    ApiKeyManager.setReasoningDisplayEnabled(SettingsActivity.this, isChecked));
```

- [ ] **Step 5: Compile check**

Run: `.\gradlew.bat assembleDebug`

Expected: SUCCESS.

---

### Task 3: ChatRequest thinking switch

**Files:**
- Modify: `app/src/main/java/com/example/carchat/data/remote/dto/ChatRequest.java`
- Create: `app/src/test/java/com/example/carchat/data/remote/dto/ChatRequestReasoningTest.java`

- [ ] **Step 1: Write JSON tests**

Create `ChatRequestReasoningTest.java`:

```java
package com.example.carchat.data.remote.dto;

import static org.junit.Assert.*;
import com.google.gson.Gson;
import com.google.gson.JsonObject;
import org.junit.Test;
import java.util.ArrayList;

public class ChatRequestReasoningTest {
    @Test
    public void disabledReasoningSerializesDisabledThinking() {
        ChatRequest request = new ChatRequest("m", "", new ArrayList<>(), null, null, false, true, false);
        JsonObject json = new Gson().toJsonTree(request).getAsJsonObject();
        assertEquals("disabled", json.getAsJsonObject("thinking").get("type").getAsString());
    }

    @Test
    public void enabledReasoningSerializesSummaryThinking() {
        ChatRequest request = new ChatRequest("m", "", new ArrayList<>(), null, null, false, true, true);
        JsonObject json = new Gson().toJsonTree(request).getAsJsonObject();
        assertEquals("enabled", json.getAsJsonObject("thinking").get("type").getAsString());
        assertEquals("summary", json.getAsJsonObject("thinking").get("summary").getAsString());
    }
}
```

- [ ] **Step 2: Run test to verify it fails**

Run: `.\gradlew.bat testDebugUnitTest --tests com.example.carchat.data.remote.dto.ChatRequestReasoningTest`

Expected: FAIL；当前最后一个 boolean 语义是 `disableThinking`。

- [ ] **Step 3: Change constructor boolean to enableReasoning**

In `ChatRequest.java`, rename last constructor parameter to `enableReasoning`, and replace the old thinking block:

```java
this.thinking = new com.google.gson.JsonObject();
if (enableReasoning) {
    this.thinking.addProperty("type", "enabled");
    this.thinking.addProperty("summary", "summary");
} else {
    this.thinking.addProperty("type", "disabled");
}
```

Keep constructor shape unchanged so call sites only need boolean value updates.

- [ ] **Step 4: Run tests**

Run: `.\gradlew.bat testDebugUnitTest --tests com.example.carchat.data.remote.dto.ChatRequestReasoningTest`

Expected: PASS.

---

### Task 4: ArkApiService SSE split

**Files:**
- Modify: `app/src/main/java/com/example/carchat/data/remote/ArkApiService.java`

- [ ] **Step 1: Add callback method**

In `StreamCallback`, add:

```java
default void onReasoningContent(String delta) {}
```

- [ ] **Step 2: Split output and reasoning delta**

Replace the combined `response.output_text.delta || response.reasoning_summary_text.delta` branch with:

```java
if ("response.output_text.delta".equals(typeStr)) {
    if (obj.has("delta")) {
        String delta = obj.get("delta").getAsString();
        if (delta != null && !delta.isEmpty()) {
            contentBuilder.append(delta);
            callback.onStreamContent(delta);
        }
    }
} else if ("response.reasoning_summary_text.delta".equals(typeStr)) {
    if (obj.has("delta")) {
        String delta = obj.get("delta").getAsString();
        if (delta != null && !delta.isEmpty()) {
            callback.onReasoningContent(delta);
        }
    }
}
```

- [ ] **Step 3: Keep fallback unchanged**

Leave the fallback `choices` branch routing `delta.getContent()` to `callback.onStreamContent(delta.getContent())`.

- [ ] **Step 4: Compile check**

Run: `.\gradlew.bat assembleDebug`

Expected: SUCCESS.

---

### Task 5: Repository and SendMessageUseCase propagation

**Files:**
- Modify: `app/src/main/java/com/example/carchat/domain/usecase/SendMessageUseCase.java`
- Modify: `app/src/main/java/com/example/carchat/data/repository/ChatRepository.java`

- [ ] **Step 1: Extend SendCallback**

In `SendMessageUseCase.java`:

```java
interface SendCallback {
    void onStreamContent(String delta);
    default void onReasoningContent(String delta) {}
    void onComplete(Message fullMessage);
    void onError(String error);
}
```

- [ ] **Step 2: Use setting when creating ChatRequest**

In `ChatRepository.sendMessage`, before `new ChatRequest`:

```java
boolean enableReasoning = ApiKeyManager.isReasoningDisplayEnabled(context);
```

Pass it as the final argument:

```java
new ChatRequest(..., webSearch, true, enableReasoning);
```

- [ ] **Step 3: Forward reasoning delta**

Inside the anonymous `ArkApiService.StreamCallback`:

```java
@Override
public void onReasoningContent(String delta) {
    mainHandler.post(() -> callback.onReasoningContent(delta));
}
```

Do not append reasoning to `fullContent`; persisted assistant content remains final answer only.

- [ ] **Step 4: Compile check**

Run: `.\gradlew.bat assembleDebug`

Expected: SUCCESS.

---

### Task 6: FunctionCallUseCase propagation

**Files:**
- Modify: `app/src/main/java/com/example/carchat/domain/usecase/FunctionCallUseCase.java`

- [ ] **Step 1: Add reasoning provider**

Add field:

```java
private final Supplier<Boolean> reasoningEnabledProvider;
```

Production constructor passes:

```java
() -> ApiKeyManager.isReasoningDisplayEnabled(context)
```

Package-private constructor should default to `() -> true` for tests.

- [ ] **Step 2: Extend callback interface**

In `FunctionCallCallback`, add:

```java
default void onReasoningContent(String delta) {}
```

- [ ] **Step 3: Use setting in initial and tool-round requests**

Before each `new ChatRequest`:

```java
boolean enableReasoning = Boolean.TRUE.equals(reasoningEnabledProvider.get());
```

Pass `enableReasoning` as final constructor argument.

- [ ] **Step 4: Forward reasoning deltas in both StreamCallbacks**

Add to both initial and tool-round callbacks:

```java
@Override
public void onReasoningContent(String delta) {
    mainThreadPoster.post(() -> callback.onReasoningContent(delta));
}
```

Do not append reasoning to `contentBuilder`, and do not feed it to video search buffering.

- [ ] **Step 5: Compile check**

Run: `.\gradlew.bat assembleDebug`

Expected: SUCCESS.

---

### Task 7: Main ChatViewModel reasoning state

**Files:**
- Modify: `app/src/main/java/com/example/carchat/ui/chat/ChatViewModel.java`

- [ ] **Step 1: Add streaming assistant helpers**

Add helpers using the existing message LiveData and current session field names:

```java
private Message ensureStreamingAssistantMessage(List<Message> list) {
    for (int i = list.size() - 1; i >= 0; i--) {
        Message msg = list.get(i);
        if ("typing".equals(msg.getContentType())) {
            msg.setContentType("text");
            msg.setContent("");
            msg.setStreaming(true);
            return msg;
        }
        if ("assistant".equals(msg.getRole()) && msg.isStreaming()) return msg;
    }
    Message placeholder = new Message(
        java.util.UUID.randomUUID().toString(), currentSessionId, "assistant", "text", "", null,
        System.currentTimeMillis());
    placeholder.setStreaming(true);
    list.add(placeholder);
    return placeholder;
}

private Message findStreamingAssistantMessage(List<Message> list) {
    for (int i = list.size() - 1; i >= 0; i--) {
        Message msg = list.get(i);
        if ("assistant".equals(msg.getRole()) && msg.isStreaming()) return msg;
    }
    return null;
}
```

Use the actual session field name if it is not `currentSessionId`.

- [ ] **Step 2: Initialize reasoning placeholder**

When adding the assistant typing/placeholder for a new request:

```java
if (ApiKeyManager.isReasoningDisplayEnabled(appContext)) {
    typingMsg.startReasoning(System.currentTimeMillis());
}
```

Use the existing context access in this ViewModel.

- [ ] **Step 3: Handle reasoning delta**

In every `SendCallback` / `FunctionCallCallback`:

```java
@Override
public void onReasoningContent(String delta) {
    List<Message> currentList = new ArrayList<>(mMessages.getValue());
    Message msg = ensureStreamingAssistantMessage(currentList);
    if (!msg.hasReasoning()) msg.startReasoning(System.currentTimeMillis());
    msg.appendReasoningContent(delta);
    mMessages.setValue(currentList);
}
```

Do not call `mLastAssistantText.setValue(...)` here.

- [ ] **Step 4: Keep final output streaming separate**

Update `onStreamContent` so it only appends to `msg.content`:

```java
Message msg = ensureStreamingAssistantMessage(currentList);
String current = msg.getContent() == null ? "" : msg.getContent();
msg.setContent(current + delta);
msg.setStreaming(true);
```

- [ ] **Step 5: Finish reasoning on completion**

Before replacing streaming message with `fullMessage`:

```java
Message streaming = findStreamingAssistantMessage(currentList);
if (streaming != null && streaming.hasReasoning()) {
    fullMessage.startReasoning(streaming.getReasoningStartTime());
    String reasoning = streaming.getReasoningContent();
    if (reasoning != null && !reasoning.isEmpty()) fullMessage.appendReasoningContent(reasoning);
    fullMessage.finishReasoning(System.currentTimeMillis());
}
fullMessage.setStreaming(false);
```

Keep final TTS trigger as final content only:

```java
mLastAssistantText.setValue(fullMessage.getContent());
```

- [ ] **Step 6: Clear stale reasoning on error and video search**

In `onError`, call `msg.clearReasoning()` before showing error content. In `onVideoSearch`, remove any `typing` or streaming assistant placeholder.

- [ ] **Step 7: Compile check**

Run: `.\gradlew.bat assembleDebug`

Expected: SUCCESS.

---

### Task 8: FloatingChatViewModel reasoning state

**Files:**
- Modify: `app/src/main/java/com/example/carchat/ui/floatpanel/FloatingChatViewModel.java`

- [ ] **Step 1: Add local helpers**

Add `ensureStreamingAssistantMessage(List<Message> list)` and `findStreamingAssistantMessage(List<Message> list)` equivalent to Task 7, using `sessionId`.

- [ ] **Step 2: Initialize reasoning on placeholder**

After creating `typingMsg`:

```java
if (ApiKeyManager.isReasoningDisplayEnabled(appContext)) {
    typingMsg.startReasoning(System.currentTimeMillis());
}
```

- [ ] **Step 3: Handle reasoning delta**

In `FunctionCallCallback`:

```java
@Override
public void onReasoningContent(String delta) {
    List<Message> currentList = new ArrayList<>(messages.getValue());
    Message msg = ensureStreamingAssistantMessage(currentList);
    if (!msg.hasReasoning()) msg.startReasoning(System.currentTimeMillis());
    msg.appendReasoningContent(delta);
    messages.setValue(currentList);
}
```

- [ ] **Step 4: Keep output and TTS final-only**

Refactor `onStreamContent` to append only to `content`. In `onComplete`, copy and finish reasoning like Task 7, then keep:

```java
mVoiceKitManager.tts().startPlay(fullMessage.getContent());
```

- [ ] **Step 5: Clear stale reasoning on error and video search**

In `onError`, call `msg.clearReasoning()` before setting error content. In `onVideoSearch`, remove streaming placeholders as well as typing placeholders.

- [ ] **Step 6: Compile check**

Run: `.\gradlew.bat assembleDebug`

Expected: SUCCESS，`windowOverlayManager.beginAutoShowVehicleChanges()` / `endAutoShowVehicleChanges()` 逻辑不变。

---

### Task 9: Assistant bubble reasoning UI

**Files:**
- Modify: `app/src/main/res/layout/item_message_assistant_text.xml`
- Modify: `app/src/main/java/com/example/carchat/ui/chat/MessageAdapter.java`

- [ ] **Step 1: Replace assistant bubble content layout**

Replace the single `TextView` inside `MaterialCardView` with a vertical `LinearLayout` containing:

```xml
<LinearLayout
    android:layout_width="wrap_content"
    android:layout_height="wrap_content"
    android:maxWidth="@dimen/bubble_max_width"
    android:orientation="vertical"
    android:padding="@dimen/bubble_padding">

    <LinearLayout
        android:id="@+id/reasoningHeader"
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:gravity="center_vertical"
        android:orientation="horizontal"
        android:visibility="gone">

        <TextView
            android:id="@+id/reasoningToggle"
            android:layout_width="wrap_content"
            android:layout_height="wrap_content"
            android:text="▼"
            android:textColor="@color/text_secondary"
            android:textSize="13sp" />

        <TextView
            android:id="@+id/reasoningTitle"
            android:layout_width="wrap_content"
            android:layout_height="wrap_content"
            android:layout_marginStart="6dp"
            android:textColor="@color/text_secondary"
            android:textSize="13sp" />
    </LinearLayout>

    <TextView
        android:id="@+id/reasoningContent"
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:layout_marginTop="6dp"
        android:lineSpacingExtra="2dp"
        android:textColor="@color/text_secondary"
        android:textSize="13sp"
        android:visibility="gone" />

    <View
        android:id="@+id/reasoningDivider"
        android:layout_width="match_parent"
        android:layout_height="1dp"
        android:layout_marginTop="8dp"
        android:layout_marginBottom="8dp"
        android:background="@color/divider"
        android:visibility="gone" />

    <TextView
        android:id="@+id/messageContent"
        android:layout_width="wrap_content"
        android:layout_height="wrap_content"
        android:textColor="@color/bubble_assistant_text"
        android:textSize="@dimen/text_size_body"
        android:lineSpacingExtra="3dp" />
</LinearLayout>
```

- [ ] **Step 2: Extend TextViewHolder**

Add fields and initialize them:

```java
View reasoningHeader;
TextView reasoningToggle;
TextView reasoningTitle;
TextView reasoningContent;
View reasoningDivider;

reasoningHeader = itemView.findViewById(R.id.reasoningHeader);
reasoningToggle = itemView.findViewById(R.id.reasoningToggle);
reasoningTitle = itemView.findViewById(R.id.reasoningTitle);
reasoningContent = itemView.findViewById(R.id.reasoningContent);
reasoningDivider = itemView.findViewById(R.id.reasoningDivider);
```

- [ ] **Step 3: Bind reasoning only for assistant text**

After markdown rendering for text messages:

```java
if (viewType == TYPE_ASSISTANT_TEXT) {
    bindReasoning(textHolder, msg);
} else {
    hideReasoning(textHolder);
}
```

Add methods:

```java
private void bindReasoning(TextViewHolder holder, Message msg) {
    if (!msg.hasReasoning()) {
        hideReasoning(holder);
        return;
    }
    holder.reasoningHeader.setVisibility(View.VISIBLE);
    holder.reasoningTitle.setText(msg.getReasoningTitle());
    holder.reasoningToggle.setText(msg.isReasoningExpanded() ? "▼" : "▶");
    holder.reasoningContent.setText(msg.getReasoningDisplayText());
    holder.reasoningContent.setVisibility(msg.isReasoningExpanded() ? View.VISIBLE : View.GONE);
    holder.reasoningDivider.setVisibility(View.VISIBLE);
    holder.reasoningHeader.setOnClickListener(v -> {
        int position = holder.getBindingAdapterPosition();
        if (position != RecyclerView.NO_POSITION) {
            msg.setReasoningExpanded(!msg.isReasoningExpanded());
            notifyItemChanged(position);
        }
    });
}

private void hideReasoning(TextViewHolder holder) {
    if (holder.reasoningHeader == null) return;
    holder.reasoningHeader.setVisibility(View.GONE);
    holder.reasoningContent.setVisibility(View.GONE);
    holder.reasoningDivider.setVisibility(View.GONE);
    holder.reasoningHeader.setOnClickListener(null);
}
```

- [ ] **Step 4: Compile check**

Run: `.\gradlew.bat assembleDebug`

Expected: SUCCESS；主聊天和悬浮窗因为共用 `MessageAdapter`，都显示同一套思考 UI。

---

### Task 10: End-to-end verification and final gate

**Files:**
- No new source files unless previous tasks require compile fixes.

- [ ] **Step 1: Run focused tests**

Run:

```powershell
.\gradlew.bat testDebugUnitTest --tests com.example.carchat.domain.model.MessageReasoningTest --tests com.example.carchat.data.remote.dto.ChatRequestReasoningTest
```

Expected: PASS. If unrelated existing test compilation fails, record the failing class and continue to the required release build after confirming source compiles.

- [ ] **Step 2: Run required release build**

Run:

```powershell
.\gradlew.bat assembleRelease
```

Expected: `BUILD SUCCESSFUL`.

- [ ] **Step 3: Manual verification checklist**

```text
1. 设置页默认“显示思考过程”开启。
2. 发送普通问题：生成中显示“正在思考...”，最终回复完成后折叠为“已思考 X 秒”。
3. 点击思考标题：可展开/折叠，最终回复不丢失 Markdown 渲染。
4. 关闭“显示思考过程”：新请求不展示思考区，请求 JSON 中 thinking.type 为 disabled。
5. 主聊天 TTS 只播最终回复，不播思考摘要。
6. 悬浮窗 TTS 只播最终回复，不播思考摘要。
7. 触发 [VIDEO_SEARCH:关键词]：只出现文本回复和视频卡片，不残留思考区。
8. 触发车控属性变化：中控面板仍弹出，多字段仍按 600ms 逐个变化/高亮。
```

- [ ] **Step 4: Inspect git diff before asking for commit confirmation**

Run:

```powershell
git status --short
git diff -- app/src/main/java app/src/main/res app/src/test/java docs/superpowers
```

Expected: 只包含 reasoning 展示功能相关修改和计划/设计文档。

- [ ] **Step 5: Ask user before commit**

Do not commit automatically. Ask the user to confirm after they review. If the user confirms, run:

```powershell
git add app/src/main/java app/src/main/res app/src/test/java docs/superpowers/specs/2026-06-12-reasoning-display-design.md docs/superpowers/plans/2026-06-12-reasoning-display-plan.md
git commit -m "新增大模型思考过程展示"
```

Expected: commit succeeds with Chinese message.

---

## 自查

- Spec coverage: 主聊天和悬浮窗展示、同气泡分区、生成中展开、完成折叠、手动折叠、内存态不入库、无真实 reasoning 占位、1000 字截断、失败移除、TTS 只播最终回复、设置开关默认开启、关闭时 disabled、视频搜索/工具/车控不受影响，均在 Task 1-10 覆盖。
- Placeholder scan: 没有保留 TBD/TODO/以后实现；所有步骤都有具体文件、代码或命令。
- Type consistency: `onReasoningContent(String delta)` 从 `ArkApiService.StreamCallback` 到 `SendCallback` / `FunctionCallCallback` / ViewModel 一致；`Message.reasoningContent` 仅 transient，不触碰 Room。
