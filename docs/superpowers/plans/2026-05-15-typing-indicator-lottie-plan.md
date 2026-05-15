# 聊天打字指示器 (Lottie) 实现计划

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 在用户发送消息后，消息列表末尾显示 Lottie 跳动圆点动画；收到第一个 SSE delta 或错误时自动消失。

**Architecture:** 复用现有 `Message` 模型，新增 `contentType="typing"` 作为标志位。`ChatViewModel` 控制插入/移除时机；`MessageAdapter` 新增 `TYPE_TYPING` 与 `TypingViewHolder` 负责渲染 Lottie 动画。

**Tech Stack:** Android (Java), Lottie 6.4.1, RecyclerView, ViewBinding

---

## 文件结构

| 文件 | 操作 | 职责 |
|---|---|---|
| `app/build.gradle.kts` | 修改 | 添加 Lottie 依赖 |
| `app/src/main/res/raw/typing_indicator.json` | 创建 | 3 圆点跳动 Lottie 动画 |
| `app/src/main/res/drawable/bg_assistant_bubble.xml` | 创建 | Assistant 消息圆角背景 |
| `app/src/main/res/layout/item_typing_indicator.xml` | 创建 | Typing indicator 布局 |
| `app/src/main/java/com/example/carchat/ui/chat/MessageAdapter.java` | 修改 | 新增 TYPE_TYPING 与 TypingViewHolder |
| `app/src/main/java/com/example/carchat/ui/chat/ChatViewModel.java` | 修改 | 插入/移除 typing 消息逻辑 |
| `app/src/test/java/com/example/carchat/ui/chat/ChatViewModelTest.java` | 修改 | 补充 typing indicator 相关测试 |

---

## Task 1: 添加 Lottie 依赖

**Files:**
- Modify: `app/build.gradle.kts`

- [ ] **Step 1: 在 dependencies 块添加 Lottie**

在 `dependencies { ... }` 中新增一行：

```kotlin
implementation("com.airbnb.android:lottie:6.4.1")
```

- [ ] **Step 2: 运行 build 验证依赖可解析**

Run: `.\gradlew.bat assembleRelease`
Expected: BUILD SUCCESSFUL（Lottie 库下载并编译通过）

- [ ] **Step 3: Commit**

```bash
git add app/build.gradle.kts
git commit -m "chore: 添加 Lottie 依赖用于打字指示器动画"
```

---

## Task 2: 创建 Lottie 动画资源

**Files:**
- Create: `app/src/main/res/raw/typing_indicator.json`

- [ ] **Step 1: 创建 typing_indicator.json**

```json
{
  "v": "5.7.0",
  "fr": 60,
  "ip": 0,
  "op": 54,
  "w": 40,
  "h": 24,
  "nm": "Typing",
  "ddd": 0,
  "assets": [],
  "layers": [
    {
      "ddd": 0,
      "ind": 1,
      "ty": 4,
      "nm": "Dot3",
      "sr": 1,
      "ks": {
        "o": { "a": 0, "k": 100 },
        "r": { "a": 0, "k": 0 },
        "p": { "a": 1, "k": [
          { "i": { "x": 0.6, "y": 1 }, "o": { "x": 0.4, "y": 0 }, "t": 12, "s": [28, 16, 0] },
          { "i": { "x": 0.6, "y": 1 }, "o": { "x": 0.4, "y": 0 }, "t": 24, "s": [28, 10, 0] },
          { "t": 36, "s": [28, 16, 0] }
        ]},
        "a": { "a": 0, "k": [0, 0, 0] },
        "s": { "a": 0, "k": [100, 100, 100] }
      },
      "ao": 0,
      "shapes": [{
        "ty": "el",
        "d": 1,
        "s": { "a": 0, "k": [4, 4] },
        "p": { "a": 0, "k": [0, 0] }
      }, {
        "ty": "fl",
        "c": { "a": 0, "k": [0.62, 0.62, 0.62, 1] },
        "o": { "a": 0, "k": 100 },
        "r": 1
      }],
      "ip": 0,
      "op": 54,
      "st": 0
    },
    {
      "ddd": 0,
      "ind": 2,
      "ty": 4,
      "nm": "Dot2",
      "sr": 1,
      "ks": {
        "o": { "a": 0, "k": 100 },
        "r": { "a": 0, "k": 0 },
        "p": { "a": 1, "k": [
          { "i": { "x": 0.6, "y": 1 }, "o": { "x": 0.4, "y": 0 }, "t": 6, "s": [20, 16, 0] },
          { "i": { "x": 0.6, "y": 1 }, "o": { "x": 0.4, "y": 0 }, "t": 18, "s": [20, 10, 0] },
          { "t": 30, "s": [20, 16, 0] }
        ]},
        "a": { "a": 0, "k": [0, 0, 0] },
        "s": { "a": 0, "k": [100, 100, 100] }
      },
      "ao": 0,
      "shapes": [{
        "ty": "el",
        "d": 1,
        "s": { "a": 0, "k": [4, 4] },
        "p": { "a": 0, "k": [0, 0] }
      }, {
        "ty": "fl",
        "c": { "a": 0, "k": [0.62, 0.62, 0.62, 1] },
        "o": { "a": 0, "k": 100 },
        "r": 1
      }],
      "ip": 0,
      "op": 54,
      "st": 0
    },
    {
      "ddd": 0,
      "ind": 3,
      "ty": 4,
      "nm": "Dot1",
      "sr": 1,
      "ks": {
        "o": { "a": 0, "k": 100 },
        "r": { "a": 0, "k": 0 },
        "p": { "a": 1, "k": [
          { "i": { "x": 0.6, "y": 1 }, "o": { "x": 0.4, "y": 0 }, "t": 0, "s": [12, 16, 0] },
          { "i": { "x": 0.6, "y": 1 }, "o": { "x": 0.4, "y": 0 }, "t": 12, "s": [12, 10, 0] },
          { "t": 24, "s": [12, 16, 0] }
        ]},
        "a": { "a": 0, "k": [0, 0, 0] },
        "s": { "a": 0, "k": [100, 100, 100] }
      },
      "ao": 0,
      "shapes": [{
        "ty": "el",
        "d": 1,
        "s": { "a": 0, "k": [4, 4] },
        "p": { "a": 0, "k": [0, 0] }
      }, {
        "ty": "fl",
        "c": { "a": 0, "k": [0.62, 0.62, 0.62, 1] },
        "o": { "a": 0, "k": 100 },
        "r": 1
      }],
      "ip": 0,
      "op": 54,
      "st": 0
    }
  ]
}
```

- [ ] **Step 2: Commit**

```bash
git add app/src/main/res/raw/typing_indicator.json
git commit -m "assets: 添加打字指示器 Lottie 动画资源"
```

---

## Task 3: 创建 Assistant 消息气泡背景

**Files:**
- Create: `app/src/main/res/drawable/bg_assistant_bubble.xml`

- [ ] **Step 1: 创建圆角矩形 drawable**

```xml
<?xml version="1.0" encoding="utf-8"?>
<shape xmlns:android="http://schemas.android.com/apk/res/android"
    android:shape="rectangle">
    <solid android:color="#F5F5F5" />
    <corners android:radius="16dp" />
</shape>
```

- [ ] **Step 2: Commit**

```bash
git add app/src/main/res/drawable/bg_assistant_bubble.xml
git commit -m "ui: 添加 assistant 消息气泡背景 drawable"
```

---

## Task 4: 创建 Typing Indicator 布局

**Files:**
- Create: `app/src/main/res/layout/item_typing_indicator.xml`

- [ ] **Step 1: 创建布局文件**

```xml
<?xml version="1.0" encoding="utf-8"?>
<FrameLayout xmlns:android="http://schemas.android.com/apk/res/android"
    xmlns:app="http://schemas.android.com/apk/res-auto"
    android:layout_width="match_parent"
    android:layout_height="wrap_content"
    android:paddingVertical="4dp">

    <LinearLayout
        android:layout_width="wrap_content"
        android:layout_height="wrap_content"
        android:layout_gravity="start"
        android:background="@drawable/bg_assistant_bubble"
        android:padding="12dp">

        <com.airbnb.lottie.LottieAnimationView
            android:id="@+id/lottieTyping"
            android:layout_width="40dp"
            android:layout_height="24dp"
            app:lottie_autoPlay="false"
            app:lottie_loop="true"
            app:lottie_rawRes="@raw/typing_indicator" />
    </LinearLayout>
</FrameLayout>
```

- [ ] **Step 2: Commit**

```bash
git add app/src/main/res/layout/item_typing_indicator.xml
git commit -m "ui: 添加 typing indicator 消息气泡布局"
```

---

## Task 5: MessageAdapter 新增 Typing 支持

**Files:**
- Modify: `app/src/main/java/com/example/carchat/ui/chat/MessageAdapter.java`

- [ ] **Step 1: 新增 TYPE_TYPING 常量**

在类顶部常量区新增：

```java
private static final int TYPE_TYPING = 4;
```

- [ ] **Step 2: 修改 getItemViewType()**

在方法开头增加 typing 判断（放在最前面，优先级最高）：

```java
@Override
public int getItemViewType(int position) {
    Message msg = messages.get(position);
    String contentType = msg.getContentType();
    if ("typing".equals(contentType)) return TYPE_TYPING;
    if ("image".equals(contentType)) return TYPE_IMAGE;
    // ... 原有逻辑不变
}
```

- [ ] **Step 3: 修改 onCreateViewHolder()**

在 switch 中新增 TYPE_TYPING 分支：

```java
case TYPE_TYPING: {
    View view = inflater.inflate(R.layout.item_typing_indicator, parent, false);
    return new TypingViewHolder(view);
}
```

- [ ] **Step 4: 修改 onBindViewHolder()**

在 switch 中新增 TYPE_TYPING 分支：

```java
case TYPE_TYPING:
    ((TypingViewHolder) holder).bind();
    break;
```

- [ ] **Step 5: 新增 TypingViewHolder 内部类**

在类末尾（FileViewHolder 之后）添加：

```java
static class TypingViewHolder extends RecyclerView.ViewHolder {
    private final com.airbnb.lottie.LottieAnimationView lottieView;

    TypingViewHolder(View itemView) {
        super(itemView);
        lottieView = itemView.findViewById(R.id.lottieTyping);
    }

    void bind() {
        if (lottieView != null) {
            lottieView.playAnimation();
        }
    }

    void cancelAnimation() {
        if (lottieView != null) {
            lottieView.cancelAnimation();
        }
    }
}
```

- [ ] **Step 6: 重写 onViewRecycled() 防止内存泄漏**

在类中新增：

```java
@Override
public void onViewRecycled(@NonNull RecyclerView.ViewHolder holder) {
    super.onViewRecycled(holder);
    if (holder instanceof TypingViewHolder) {
        ((TypingViewHolder) holder).cancelAnimation();
    }
}
```

- [ ] **Step 7: 运行 build 验证编译通过**

Run: `.\gradlew.bat assembleRelease`
Expected: BUILD SUCCESSFUL

- [ ] **Step 8: Commit**

```bash
git add app/src/main/java/com/example/carchat/ui/chat/MessageAdapter.java
git commit -m "feat: MessageAdapter 新增 TYPE_TYPING 与 TypingViewHolder"
```

---

## Task 6: ChatViewModel 插入/移除 Typing 消息

**Files:**
- Modify: `app/src/main/java/com/example/carchat/ui/chat/ChatViewModel.java`

- [ ] **Step 1: 新增 removeTypingIndicator() 辅助方法**

在 `clearError()` 方法之后添加：

```java
private void removeTypingIndicator() {
    List<Message> currentList = messages.getValue();
    if (currentList == null) return;
    List<Message> updated = new ArrayList<>(currentList);
    boolean removed = false;
    for (int i = updated.size() - 1; i >= 0; i--) {
        if ("typing".equals(updated.get(i).getContentType())) {
            updated.remove(i);
            removed = true;
        }
    }
    if (removed) {
        messages.setValue(updated);
    }
}
```

- [ ] **Step 2: 修改 sendMessage() 在发送后插入 typing 消息**

在 `// Add user message to local list` 代码块之后、`sendMessageUseCase.execute()` 之前，插入：

```java
// Add typing indicator placeholder
Message typingMsg = new Message(
    java.util.UUID.randomUUID().toString(),
    sid, "assistant", "typing", "", null,
    System.currentTimeMillis()
);
typingMsg.setStreaming(true);
current.add(typingMsg);
messages.setValue(current);
```

注意：需要把 `current` 变量作用域扩大，或者重新获取。当前代码中 `current` 在 userMsg 添加后就已经 `setValue`，所以需要调整：

把原有代码：
```java
// Add user message to local list
List<Message> current = new ArrayList<>(messages.getValue());
Message userMsg = new Message(...);
current.add(userMsg);
messages.setValue(current);
```

修改为（在 `setValue` 后追加 typing）：

```java
// Add user message to local list
List<Message> current = new ArrayList<>(messages.getValue());
Message userMsg = new Message(
    java.util.UUID.randomUUID().toString(),
    sid, "user", contentType, trimmed, null,
    System.currentTimeMillis()
);
current.add(userMsg);

// Add typing indicator placeholder
Message typingMsg = new Message(
    java.util.UUID.randomUUID().toString(),
    sid, "assistant", "typing", "", null,
    System.currentTimeMillis()
);
typingMsg.setStreaming(true);
current.add(typingMsg);

messages.setValue(current);
```

- [ ] **Step 3: 修改 onStreamContent() 移除 typing 并创建 placeholder**

把原有的 onStreamContent lambda：

```java
@Override
public void onStreamContent(String delta) {
    List<Message> currentList = messages.getValue();
    if (currentList != null) {
        Message last = currentList.isEmpty() ? null
            : currentList.get(currentList.size() - 1);
        if (last == null || !("assistant".equals(last.getRole()) && last.isStreaming())) {
            // lazy-create placeholder
        } else {
            last.setContent(last.getContent() + delta);
        }
    }
}
```

修改为：

```java
@Override
public void onStreamContent(String delta) {
    List<Message> currentList = messages.getValue();
    if (currentList == null) return;

    List<Message> updated = new ArrayList<>(currentList);
    // Remove typing indicator if present
    boolean hadTyping = false;
    for (int i = updated.size() - 1; i >= 0; i--) {
        if ("typing".equals(updated.get(i).getContentType())) {
            updated.remove(i);
            hadTyping = true;
        }
    }

    Message last = updated.isEmpty() ? null : updated.get(updated.size() - 1);
    if (last == null || !("assistant".equals(last.getRole()) && last.isStreaming())) {
        Message placeholder = new Message(
            java.util.UUID.randomUUID().toString(),
            sid, "assistant", "text", delta, null,
            System.currentTimeMillis());
        placeholder.setStreaming(true);
        updated.add(placeholder);
        messages.setValue(updated);
    } else {
        last.setContent(last.getContent() + delta);
        if (hadTyping) {
            messages.setValue(updated);
        } else {
            messages.setValue(new ArrayList<>(updated));
        }
    }
}
```

- [ ] **Step 4: 修改 onComplete() 移除残留 typing**

在 `onComplete` 方法开头调用 `removeTypingIndicator()`：

```java
@Override
public void onComplete(Message fullMessage) {
    removeTypingIndicator(); // 确保 typing 已移除
    List<Message> currentList = new ArrayList<>(messages.getValue());
    // ... 原有逻辑不变
}
```

- [ ] **Step 5: 修改 onError() 移除 typing**

在 `onError` 方法开头调用 `removeTypingIndicator()`：

```java
@Override
public void onError(String err) {
    removeTypingIndicator(); // 确保 typing 已移除
    List<Message> currentList = new ArrayList<>(messages.getValue());
    // ... 原有逻辑不变
}
```

- [ ] **Step 6: 运行 build 验证编译通过**

Run: `.\gradlew.bat assembleRelease`
Expected: BUILD SUCCESSFUL

- [ ] **Step 7: Commit**

```bash
git add app/src/main/java/com/example/carchat/ui/chat/ChatViewModel.java
git commit -m "feat: ChatViewModel 新增 typing indicator 插入/移除逻辑"
```

---

## Task 7: 更新单元测试

**Files:**
- Modify: `app/src/test/java/com/example/carchat/ui/chat/ChatViewModelTest.java`

- [ ] **Step 1: 修改 sendText_addsUserMessageToList 断言**

用户消息发送后列表应有 2 条（user + typing）：

```java
@Test
public void sendText_addsUserMessageToList() {
    viewModel.setCurrentSession("session-1");
    viewModel.sendText("Hello world");

    List<Message> messages = viewModel.getMessages().getValue();
    assertNotNull(messages);
    assertEquals(2, messages.size()); // user message + typing indicator

    Message userMsg = messages.get(0);
    assertEquals("user", userMsg.getRole());
    assertEquals("Hello world", userMsg.getContent());

    Message typingMsg = messages.get(1);
    assertEquals("assistant", typingMsg.getRole());
    assertEquals("typing", typingMsg.getContentType());
}
```

- [ ] **Step 2: 修改 sendText_addsAssistantPlaceholder 测试**

```java
@Test
public void sendText_addsAssistantPlaceholder() {
    viewModel.setCurrentSession("session-1");
    viewModel.sendText("Hi");

    verify(sendMessageUseCase).execute(
        eq("session-1"), eq("Hi"), eq(false), callbackCaptor.capture());

    // First delta removes typing indicator and creates assistant placeholder
    callbackCaptor.getValue().onStreamContent("Hello");

    List<Message> messages = viewModel.getMessages().getValue();
    assertNotNull(messages);
    assertEquals(2, messages.size()); // user + assistant placeholder

    Message placeholder = messages.get(1);
    assertEquals("assistant", placeholder.getRole());
    assertTrue(placeholder.isStreaming());
    assertEquals("text", placeholder.getContentType());
}
```

- [ ] **Step 3: 新增测试：typingIndicatorRemovedOnStreamContent**

```java
@Test
public void typingIndicatorRemovedOnFirstDelta() {
    viewModel.setCurrentSession("session-1");
    viewModel.sendText("Test");

    verify(sendMessageUseCase).execute(
        eq("session-1"), eq("Test"), eq(false), callbackCaptor.capture());

    // Before delta: user + typing
    assertEquals(2, viewModel.getMessages().getValue().size());
    assertEquals("typing", viewModel.getMessages().getValue().get(1).getContentType());

    // First delta
    callbackCaptor.getValue().onStreamContent("X");

    // After delta: user + assistant placeholder (no typing)
    List<Message> messages = viewModel.getMessages().getValue();
    assertEquals(2, messages.size());
    assertEquals("text", messages.get(1).getContentType());
}
```

- [ ] **Step 4: 新增测试：typingIndicatorRemovedOnError**

```java
@Test
public void typingIndicatorRemovedOnError() {
    viewModel.setCurrentSession("session-1");
    viewModel.sendText("Test");

    verify(sendMessageUseCase).execute(
        eq("session-1"), eq("Test"), eq(false), callbackCaptor.capture());

    assertEquals(2, viewModel.getMessages().getValue().size());

    callbackCaptor.getValue().onError("Network error");

    List<Message> messages = viewModel.getMessages().getValue();
    assertEquals(1, messages.size()); // only user message remains
    assertEquals("user", messages.get(0).getRole());
}
```

- [ ] **Step 5: 运行测试**

Run: `.\gradlew.bat test`
Expected: 17 tests passed, BUILD SUCCESSFUL

- [ ] **Step 6: Commit**

```bash
git add app/src/test/java/com/example/carchat/ui/chat/ChatViewModelTest.java
git commit -m "test: 补充 typing indicator 相关单元测试"
```

---

## Task 8: 最终验证

- [ ] **Step 1: 全量构建**

Run: `.\gradlew.bat assembleRelease`
Expected: BUILD SUCCESSFUL

- [ ] **Step 2: 全量测试**

Run: `.\gradlew.bat test`
Expected: 所有测试通过

- [ ] **Step 3: 最终提交（如需要）**

---

## 自检清单

### Spec 覆盖度

| 设计需求 | 实现任务 |
|---|---|
| Lottie 依赖 | Task 1 |
| Lottie JSON 资源 | Task 2 |
| Assistant 气泡背景 | Task 3 |
| Typing 布局 | Task 4 |
| Adapter 新增 TYPE_TYPING | Task 5 |
| ViewModel 插入/移除逻辑 | Task 6 |
| 内存管理（cancelAnimation） | Task 5 Step 6 |
| 单元测试 | Task 7 |

### 无占位符检查
- [x] 无 TBD / TODO / implement later
- [x] 每个步骤包含完整代码或命令
- [x] 无 "类似 Task N" 的省略

### 类型一致性
- `contentType` 统一使用字符串 `"typing"`
- `TYPE_TYPING = 4` 常量值固定
- `LottieAnimationView` 类名一致（`com.airbnb.lottie.LottieAnimationView`）
- `setStreaming(true)` 用于 typing 和 assistant placeholder
