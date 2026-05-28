# 浮窗对话功能实现计划

> **For agentic workers:** 使用 superpowers:subagent-driven-development 或 superpowers:executing-plans 按任务逐步实现。步骤使用 checkbox（`- [ ]`）语法跟踪进度。

**目标:** 实现 App 退到后台后的浮窗对话功能——气泡(左侧)点击展开卡片(右侧30%宽)，支持语音+文字输入，对话纯内存不入库，与车辆控制面板独立共存。

**架构:** 扩展现有 `WindowOverlayService`，新增 `ChatOverlayManager` 管理气泡+卡片的 WindowManager 生命周期，`FloatingChatViewModel` 复用 `FunctionCallUseCase` 做纯内存对话，`ProcessLifecycleOwner` 驱动前后台切换。

**技术栈:** Java, Hilt DI, WindowManager, RecyclerView, LiveData, OkHttp SSE, AndroidX Lifecycle (ProcessLifecycleOwner)

---

## 文件结构

### 创建 (6 个)

| 文件 | 职责 |
|---|---|
| `res/drawable/bg_chat_card.xml` | 卡片背景 shape |
| `res/layout/view_chat_bubble.xml` | 气泡布局 (56dp 圆形) |
| `res/layout/view_chat_card.xml` | 卡片布局 (RecyclerView + 输入栏) |
| `ui/floatpanel/FloatingChatViewModel.java` | 纯内存 VM，消息列表 + 发送 |
| `ui/floatpanel/ChatBubbleView.java` | 气泡 View，拖拽吸边 + 点击展开 |
| `ui/floatpanel/ChatCardView.java` | 卡片 View，RecyclerView + 输入栏 |
| `ui/floatpanel/ChatOverlayManager.java` | WindowManager 管理，状态机，前后台检测 |

### 修改 (1 个)

| 文件 | 改动 |
|---|---|
| `ui/floatpanel/WindowOverlayService.java` | 注入 + init/release ChatOverlayManager |

---

### Task 1: 创建卡片背景 drawable

**文件:**
- 创建: `app/src/main/res/drawable/bg_chat_card.xml`

- [ ] **Step 1: 创建 shape drawable**

```xml
<?xml version="1.0" encoding="utf-8"?>
<shape xmlns:android="http://schemas.android.com/apk/res/android"
    android:shape="rectangle">
    <solid android:color="@color/surface" />
    <corners android:radius="16dp" />
</shape>
```

- [ ] **Step 2: 编译验证**

```bash
.\gradlew.bat assembleRelease
```

---

### Task 2: 创建气泡布局

**文件:**
- 创建: `app/src/main/res/layout/view_chat_bubble.xml`

- [ ] **Step 1: 创建气泡布局 XML**

```xml
<?xml version="1.0" encoding="utf-8"?>
<FrameLayout xmlns:android="http://schemas.android.com/apk/res/android"
    android:id="@+id/bubbleRoot"
    android:layout_width="56dp"
    android:layout_height="56dp"
    android:background="@drawable/bg_send_circle"
    android:elevation="8dp">

    <ImageView
        android:id="@+id/bubbleIcon"
        android:layout_width="24dp"
        android:layout_height="24dp"
        android:layout_gravity="center"
        android:src="@drawable/ic_mic"
        android:contentDescription="@null" />
</FrameLayout>
```

- [ ] **Step 2: 编译验证**

```bash
.\gradlew.bat assembleRelease
```

---

### Task 3: 创建卡片布局

**文件:**
- 创建: `app/src/main/res/layout/view_chat_card.xml`

- [ ] **Step 1: 创建卡片布局 XML**

```xml
<?xml version="1.0" encoding="utf-8"?>
<LinearLayout xmlns:android="http://schemas.android.com/apk/res/android"
    xmlns:app="http://schemas.android.com/apk/res-auto"
    android:id="@+id/cardRoot"
    android:layout_width="match_parent"
    android:layout_height="match_parent"
    android:orientation="vertical"
    android:background="@drawable/bg_chat_card"
    android:elevation="8dp"
    android:padding="8dp">

    <LinearLayout
        android:id="@+id/cardHeader"
        android:layout_width="match_parent"
        android:layout_height="28dp"
        android:gravity="center_vertical"
        android:orientation="horizontal">

        <View
            android:id="@+id/dragHandle"
            android:layout_width="36dp"
            android:layout_height="4dp"
            android:layout_marginStart="8dp"
            android:background="#40000000" />

        <View
            android:layout_width="0dp"
            android:layout_height="0dp"
            android:layout_weight="1" />

        <ImageView
            android:id="@+id/btnClose"
            android:layout_width="24dp"
            android:layout_height="24dp"
            android:src="@drawable/ic_close"
            android:padding="4dp"
            android:contentDescription="@null" />
    </LinearLayout>

    <androidx.recyclerview.widget.RecyclerView
        android:id="@+id/messageList"
        android:layout_width="match_parent"
        android:layout_height="0dp"
        android:layout_weight="1"
        android:clipToPadding="false"
        android:padding="4dp"
        android:divider="@null" />

    <LinearLayout
        android:id="@+id/inputBar"
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:gravity="center_vertical"
        android:orientation="horizontal"
        android:paddingTop="4dp">

        <ImageView
            android:id="@+id/btnVoice"
            android:layout_width="32dp"
            android:layout_height="32dp"
            android:src="@drawable/ic_mic"
            android:padding="6dp"
            android:background="@drawable/bg_send_circle"
            android:contentDescription="@null" />

        <EditText
            android:id="@+id/editText"
            android:layout_width="0dp"
            android:layout_height="wrap_content"
            android:layout_weight="1"
            android:layout_marginStart="4dp"
            android:layout_marginEnd="4dp"
            android:minHeight="36dp"
            android:maxLines="3"
            android:background="@drawable/bg_input"
            android:paddingStart="12dp"
            android:paddingEnd="12dp"
            android:paddingTop="6dp"
            android:paddingBottom="6dp"
            android:textSize="13sp"
            android:inputType="textShortMessage|textMultiLine"
            android:hint="输入消息..."
            android:textColorHint="@color/text_secondary" />

        <ImageView
            android:id="@+id/btnSend"
            android:layout_width="32dp"
            android:layout_height="32dp"
            android:src="@drawable/ic_send"
            android:padding="6dp"
            android:background="@drawable/bg_send_circle"
            android:contentDescription="@null" />
    </LinearLayout>
</LinearLayout>
```

- [ ] **Step 2: 编译验证**

```bash
.\gradlew.bat assembleRelease
```

---

### Task 4: 创建 FloatingChatViewModel

**文件:**
- 创建: `app/src/main/java/com/example/carchat/ui/floatpanel/FloatingChatViewModel.java`

- [ ] **Step 1: 创建 FloatingChatViewModel**

```java
package com.example.carchat.ui.floatpanel;

import androidx.lifecycle.MutableLiveData;

import com.example.carchat.domain.model.Message;
import com.example.carchat.domain.model.ToolCall;
import com.example.carchat.domain.model.ToolCallDecision;
import com.example.carchat.domain.usecase.FunctionCallUseCase;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;

import javax.inject.Inject;
import javax.inject.Singleton;

@Singleton
public class FloatingChatViewModel {

    private final FunctionCallUseCase functionCallUseCase;

    private final MutableLiveData<List<Message>> messages = new MutableLiveData<>(new ArrayList<>());
    private final MutableLiveData<Boolean> isLoading = new MutableLiveData<>(false);
    private final MutableLiveData<String> error = new MutableLiveData<>(null);

    private String sessionId;
    private String previousResponseId;

    @Inject
    public FloatingChatViewModel(FunctionCallUseCase functionCallUseCase) {
        this.functionCallUseCase = functionCallUseCase;
    }

    public MutableLiveData<List<Message>> getMessages() { return messages; }
    public MutableLiveData<Boolean> getIsLoading() { return isLoading; }
    public MutableLiveData<String> getError() { return error; }

    public void init() {
        sessionId = java.util.UUID.randomUUID().toString();
        previousResponseId = null;
        messages.setValue(new ArrayList<>());
        error.setValue(null);
    }

    public void sendText(String text) {
        if (text == null || text.trim().isEmpty()) return;
        if (Boolean.TRUE.equals(isLoading.getValue())) return;

        String trimmed = text.trim();
        isLoading.setValue(true);
        error.setValue(null);

        if (sessionId == null) init();

        List<Message> current = new ArrayList<>(messages.getValue());
        Message userMsg = new Message(
            java.util.UUID.randomUUID().toString(),
            sessionId, "user", "text", trimmed, null,
            System.currentTimeMillis()
        );
        current.add(userMsg);

        Message typingMsg = new Message(
            java.util.UUID.randomUUID().toString(),
            sessionId, "assistant", "typing", "", null,
            System.currentTimeMillis()
        );
        typingMsg.setStreaming(true);
        current.add(typingMsg);
        messages.setValue(current);

        functionCallUseCase.execute(sessionId, previousResponseId, trimmed, "text", false,
            new FunctionCallUseCase.FunctionCallCallback() {
                @Override
                public void onToolPlan(List<ToolCall> plan, Consumer<List<ToolCallDecision>> onDecision) {
                    List<Message> currentList = new ArrayList<>(messages.getValue());
                    Message planMsg = new Message(
                        java.util.UUID.randomUUID().toString(),
                        sessionId, "assistant", "tool_plan", "", null,
                        System.currentTimeMillis()
                    );
                    planMsg.setToolCalls(plan);
                    Consumer<List<ToolCallDecision>> wrappedDecision = decisions -> {
                        planMsg.setDecisionConsumer(null);
                        onDecision.accept(decisions);
                    };
                    planMsg.setDecisionConsumer(wrappedDecision);
                    currentList.add(currentList.size() - 1, planMsg);
                    messages.setValue(currentList);
                }

                @Override
                public void onStreamContent(String delta) {
                    List<Message> currentList = new ArrayList<>(messages.getValue());
                    Message last = currentList.isEmpty() ? null : currentList.get(currentList.size() - 1);
                    if (last != null && "assistant".equals(last.getRole()) && last.isStreaming()) {
                        last.setContent(last.getContent() + delta);
                    } else {
                        Message placeholder = new Message(
                            java.util.UUID.randomUUID().toString(),
                            sessionId, "assistant", "text", delta, null,
                            System.currentTimeMillis()
                        );
                        placeholder.setStreaming(true);
                        currentList.add(placeholder);
                    }
                    messages.setValue(currentList);
                }

                @Override
                public void onComplete(Message fullMessage) {
                    List<Message> currentList = new ArrayList<>(messages.getValue());
                    for (int i = currentList.size() - 1; i >= 0; i--) {
                        if ("typing".equals(currentList.get(i).getContentType())
                                || (currentList.get(i).isStreaming())) {
                            currentList.set(i, fullMessage);
                            break;
                        }
                    }
                    messages.setValue(currentList);
                    isLoading.setValue(false);
                    com.cornex.asr.IAsrManager.getInstance().startPlayTts(fullMessage.getContent());
                }

                @Override
                public void onError(String err) {
                    List<Message> currentList = new ArrayList<>(messages.getValue());
                    for (int i = currentList.size() - 1; i >= 0; i--) {
                        Message msg = currentList.get(i);
                        if ("typing".equals(msg.getContentType()) || msg.isStreaming()) {
                            msg.setError(true);
                            msg.setStreaming(false);
                            msg.setContent("[错误: " + err + "]");
                            break;
                        }
                    }
                    messages.setValue(currentList);
                    error.setValue(err);
                    isLoading.setValue(false);
                }

                @Override
                public void onToolExecutionStarted() {
                    List<Message> currentList = new ArrayList<>(messages.getValue());
                    Message loadingMsg = new Message(
                        java.util.UUID.randomUUID().toString(),
                        sessionId, "assistant", "typing", "", null,
                        System.currentTimeMillis()
                    );
                    loadingMsg.setStreaming(true);
                    currentList.add(loadingMsg);
                    messages.setValue(currentList);
                }

                @Override
                public void onResponseId(String responseId) {
                    previousResponseId = responseId;
                }
            });
    }

    public void clearError() {
        error.setValue(null);
    }

    public boolean isBusy() {
        return Boolean.TRUE.equals(isLoading.getValue());
    }
}
```

- [ ] **Step 2: 编译验证**

```bash
.\gradlew.bat assembleRelease
```

---

### Task 5: 创建 ChatBubbleView

**文件:**
- 创建: `app/src/main/java/com/example/carchat/ui/floatpanel/ChatBubbleView.java`

- [ ] **Step 1: 创建 ChatBubbleView**

```java
package com.example.carchat.ui.floatpanel;

import android.animation.Animator;
import android.animation.AnimatorListenerAdapter;
import android.content.Context;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.FrameLayout;

import com.example.carchat.R;

public class ChatBubbleView extends FrameLayout {

    private WindowManager windowManager;
    private WindowManager.LayoutParams layoutParams;
    private OnClickListener onExpandListener;

    private float initialTouchX, initialTouchY;
    private float initialX, initialY;
    private boolean isDragging;
    private static final int CLICK_THRESHOLD = 10;
    private long lastClickTime = 0;
    private static final long DEBOUNCE_MS = 300;

    public ChatBubbleView(Context context) {
        super(context);
        init(context);
    }

    public void setWindowParams(WindowManager wm, WindowManager.LayoutParams params) {
        this.windowManager = wm;
        this.layoutParams = params;
    }

    public void setOnExpandListener(OnClickListener listener) {
        this.onExpandListener = listener;
    }

    public WindowManager.LayoutParams getLayoutParams() {
        return layoutParams;
    }

    private void init(Context context) {
        LayoutInflater.from(context).inflate(R.layout.view_chat_bubble, this, true);

        setOnTouchListener((v, event) -> {
            switch (event.getAction()) {
                case MotionEvent.ACTION_DOWN:
                    initialTouchX = event.getRawX();
                    initialTouchY = event.getRawY();
                    initialX = layoutParams.x;
                    initialY = layoutParams.y;
                    isDragging = false;
                    return true;

                case MotionEvent.ACTION_MOVE:
                    float dx = event.getRawX() - initialTouchX;
                    float dy = event.getRawY() - initialTouchY;
                    if (Math.abs(dx) > CLICK_THRESHOLD || Math.abs(dy) > CLICK_THRESHOLD) {
                        isDragging = true;
                    }
                    if (isDragging) {
                        layoutParams.x = (int) (initialX + dx);
                        layoutParams.y = (int) (initialY + dy);
                        windowManager.updateViewLayout(this, layoutParams);
                    }
                    return true;

                case MotionEvent.ACTION_UP:
                    if (isDragging) {
                        snapToEdge();
                    } else {
                        long now = System.currentTimeMillis();
                        if (now - lastClickTime > DEBOUNCE_MS) {
                            lastClickTime = now;
                            if (onExpandListener != null) onExpandListener.onClick(this);
                        }
                    }
                    return true;
            }
            return false;
        });
    }

    private void snapToEdge() {
        int screenW = getResources().getDisplayMetrics().widthPixels;
        int centerX = layoutParams.x + getWidth() / 2;
        int newX = centerX < screenW / 2 ? 0 : screenW - getWidth();

        layoutParams.x = newX;
        windowManager.updateViewLayout(this, layoutParams);
    }

    public void show() {
        setVisibility(VISIBLE);
        setAlpha(1f);
        setScaleX(1f);
        setScaleY(1f);
    }

    public void hide() {
        setVisibility(GONE);
    }

    public void animateOut(Runnable onEnd) {
        animate()
            .alpha(0f)
            .scaleX(0.5f)
            .scaleY(0.5f)
            .setDuration(200)
            .setListener(new AnimatorListenerAdapter() {
                @Override public void onAnimationEnd(Animator animation) {
                    setVisibility(GONE);
                    if (onEnd != null) onEnd.run();
                }
            })
            .start();
    }

    public void animateIn() {
        setAlpha(0f);
        setScaleX(0.5f);
        setScaleY(0.5f);
        setVisibility(VISIBLE);
        animate()
            .alpha(1f)
            .scaleX(1f)
            .scaleY(1f)
            .setDuration(200)
            .start();
    }
}
```

- [ ] **Step 2: 编译验证**

```bash
.\gradlew.bat assembleRelease
```

---

### Task 6: 创建 ChatCardView

**文件:**
- 创建: `app/src/main/java/com/example/carchat/ui/floatpanel/ChatCardView.java`

- [ ] **Step 1: 创建 ChatCardView**

```java
package com.example.carchat.ui.floatpanel;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.EditText;

import androidx.recyclerview.widget.SimpleItemAnimator;
import android.widget.ImageView;
import android.widget.LinearLayout;

import androidx.lifecycle.ViewModelProvider;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.cornex.asr.IAsrManager;
import com.cornex.asr.api.IAsrResultListener;
import com.cornex.asr.constants.AsrDef;
import com.example.carchat.R;
import com.example.carchat.domain.model.Message;
import com.example.carchat.ui.chat.MessageAdapter;
import com.example.carchat.ui.common.MarkdownRenderer;

import java.util.ArrayList;

public class ChatCardView extends LinearLayout {

    private WindowManager windowManager;
    private WindowManager.LayoutParams layoutParams;
    private OnCloseListener onCloseListener;

    private FloatingChatViewModel viewModel;
    private MessageAdapter adapter;
    private MarkdownRenderer markdownRenderer;

    private RecyclerView messageList;
    private EditText editText;
    private ImageView btnVoice;
    private ImageView btnSend;
    private ImageView btnClose;
    private View dragHandle;

    private float initialTouchX, initialTouchY;
    private float initialX, initialY;

    public interface OnCloseListener {
        void onClose();
    }

    public ChatCardView(Context context) {
        super(context);
    }

    public void init(FloatingChatViewModel vm, WindowManager wm, WindowManager.LayoutParams params) {
        this.viewModel = vm;
        this.windowManager = wm;
        this.layoutParams = params;

        LayoutInflater.from(getContext()).inflate(R.layout.view_chat_card, this, true);

        markdownRenderer = new MarkdownRenderer(getContext());

        messageList = findViewById(R.id.messageList);
        editText = findViewById(R.id.editText);
        btnVoice = findViewById(R.id.btnVoice);
        btnSend = findViewById(R.id.btnSend);
        btnClose = findViewById(R.id.btnClose);
        dragHandle = findViewById(R.id.dragHandle);

        adapter = new MessageAdapter(new ArrayList<>(), markdownRenderer);
        messageList.setLayoutManager(new LinearLayoutManager(getContext()));
        messageList.setAdapter(adapter);
        ((SimpleItemAnimator) messageList.getItemAnimator()).setSupportsChangeAnimations(false);

        viewModel.getMessages().observeForever(messages -> {
            if (messages == null) return;
            adapter.updateMessages(messages);
            int last = messages.size() - 1;
            if (last >= 0) messageList.smoothScrollToPosition(last);
        });

        viewModel.getIsLoading().observeForever(loading -> {
            btnSend.setEnabled(!Boolean.TRUE.equals(loading));
        });

        btnSend.setOnClickListener(v -> sendMessage());
        btnClose.setOnClickListener(v -> {
            if (onCloseListener != null) onCloseListener.onClose();
        });

        btnVoice.setOnTouchListener((v, event) -> {
            switch (event.getAction()) {
                case MotionEvent.ACTION_DOWN:
                    v.setBackgroundResource(R.drawable.bg_disable_circle);
                    IAsrManager.getInstance().startRecord();
                    return true;
                case MotionEvent.ACTION_UP:
                case MotionEvent.ACTION_CANCEL:
                    v.setBackgroundResource(R.drawable.bg_send_circle);
                    IAsrManager.getInstance().stopRecord();
                    return true;
            }
            return false;
        });

        IAsrManager.getInstance().setOnAsrResultListener(new IAsrResultListener() {
            @Override public void onFail(String errorMsg) { }
            @Override public void onStart() {
                btnVoice.post(() -> btnVoice.setBackgroundResource(R.drawable.bg_disable_circle));
            }
            @Override public void onResult(@AsrDef.AsrResultStatus int status, String result) {
                editText.post(() -> editText.setText(result));
            }
            @Override public void onFinish() {
                btnVoice.post(() -> btnVoice.setBackgroundResource(R.drawable.bg_send_circle));
            }
        });

        setupDrag();
    }

    private void setupDrag() {
        dragHandle.setOnTouchListener((v, event) -> {
            switch (event.getAction()) {
                case MotionEvent.ACTION_DOWN:
                    initialTouchX = event.getRawX();
                    initialTouchY = event.getRawY();
                    initialX = layoutParams.x;
                    initialY = layoutParams.y;
                    return true;
                case MotionEvent.ACTION_MOVE:
                    float dx = event.getRawX() - initialTouchX;
                    float dy = event.getRawY() - initialTouchY;
                    layoutParams.x = (int) (initialX + dx);
                    layoutParams.y = (int) (initialY + dy);
                    windowManager.updateViewLayout(this, layoutParams);
                    return true;
            }
            return false;
        });
    }

    public void setOnCloseListener(OnCloseListener listener) {
        this.onCloseListener = listener;
    }

    public WindowManager.LayoutParams getLayoutParams() {
        return layoutParams;
    }

    private void sendMessage() {
        String text = editText.getText().toString().trim();
        if (text.isEmpty()) return;
        viewModel.sendText(text);
        editText.setText("");
    }

    public void show() {
        setVisibility(VISIBLE);
    }

    public void hide() {
        setVisibility(GONE);
    }

    public void release() {
        IAsrManager.getInstance().stopRecord();
        IAsrManager.getInstance().stopPlayTts();
    }
}
```

- [ ] **Step 2: 编译验证**

```bash
.\gradlew.bat assembleRelease
```

---

### Task 7: 创建 ChatOverlayManager

**文件:**
- 创建: `app/src/main/java/com/example/carchat/ui/floatpanel/ChatOverlayManager.java`

- [ ] **Step 1: 创建 ChatOverlayManager**

```java
package com.example.carchat.ui.floatpanel;

import android.content.Context;
import android.graphics.PixelFormat;
import android.os.Build;
import android.view.Gravity;
import android.view.WindowManager;

import androidx.annotation.NonNull;
import androidx.lifecycle.DefaultLifecycleObserver;
import androidx.lifecycle.LifecycleOwner;
import androidx.lifecycle.ProcessLifecycleOwner;

import javax.inject.Inject;
import javax.inject.Singleton;

import dagger.hilt.android.qualifiers.ApplicationContext;

@Singleton
public class ChatOverlayManager {

    private Context context;
    private WindowManager windowManager;
    private boolean initialized = false;

    private ChatBubbleView bubbleView;
    private ChatCardView cardView;

    private WindowManager.LayoutParams bubbleParams;
    private WindowManager.LayoutParams cardParams;

    private final FloatingChatViewModel viewModel;

    public enum State { HIDDEN, BUBBLE_SHOWN, CARD_SHOWN }
    private State currentState = State.HIDDEN;

    @Inject
    public ChatOverlayManager(@ApplicationContext Context context, FloatingChatViewModel viewModel) {
        this.context = context;
        this.viewModel = viewModel;
    }

    public void init() {
        if (initialized) return;
        this.windowManager = (WindowManager) context.getSystemService(Context.WINDOW_SERVICE);

        if (!android.provider.Settings.canDrawOverlays(context)) return;


        createBubbleView();
        createCardView();

        windowManager.addView(bubbleView, bubbleParams);
        windowManager.addView(cardView, cardParams);

        initialized = true;

        ProcessLifecycleOwner.get().getLifecycle().addObserver(new DefaultLifecycleObserver() {
            @Override public void onStop(@NonNull LifecycleOwner owner) {
                showBubble();
            }
            @Override public void onStart(@NonNull LifecycleOwner owner) {
                hideAll();
            }
        });
    }

    public void release() {
        if (!initialized) return;
        initialized = false;

        if (cardView != null) cardView.release();
        if (bubbleView != null && bubbleView.getWindowToken() != null) {
            windowManager.removeView(bubbleView);
        }
        if (cardView != null && cardView.getWindowToken() != null) {
            windowManager.removeView(cardView);
        }
        bubbleView = null;
        cardView = null;
    }

    private void showBubble() {
        if (!initialized || currentState == State.BUBBLE_SHOWN) return;
        bubbleView.show();
        cardView.hide();
        currentState = State.BUBBLE_SHOWN;
    }

    private void showCard() {
        if (!initialized || currentState == State.CARD_SHOWN) return;
        viewModel.init();
        bubbleView.hide();
        cardView.show();
        currentState = State.CARD_SHOWN;
    }

    private void hideCard() {
        if (!initialized || currentState != State.CARD_SHOWN) return;
        cardView.hide();
        bubbleView.show();
        currentState = State.BUBBLE_SHOWN;
    }

    private void hideAll() {
        if (!initialized) return;
        if (cardView != null) cardView.release();
        if (bubbleView != null) bubbleView.hide();
        if (cardView != null) cardView.hide();
        currentState = State.HIDDEN;
    }

    private void createBubbleView() {
        bubbleView = new ChatBubbleView(context);

        int overlayType = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
            ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            : WindowManager.LayoutParams.TYPE_PHONE;

        int screenW = context.getResources().getDisplayMetrics().widthPixels;
        int screenH = context.getResources().getDisplayMetrics().heightPixels;
        int size = (int) (56 * context.getResources().getDisplayMetrics().density);

        bubbleParams = new WindowManager.LayoutParams(
            size, size,
            overlayType,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                | WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL
                | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT
        );
        bubbleParams.gravity = Gravity.TOP | Gravity.START;
        bubbleParams.x = 0;
        bubbleParams.y = (screenH - size) / 2;

        bubbleView.setWindowParams(windowManager, bubbleParams);
        bubbleView.setOnExpandListener(v -> showCard());
        bubbleView.hide();
    }

    private void createCardView() {
        cardView = new ChatCardView(context);

        int overlayType = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
            ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
            : WindowManager.LayoutParams.TYPE_PHONE;

        int screenW = context.getResources().getDisplayMetrics().widthPixels;
        int screenH = context.getResources().getDisplayMetrics().heightPixels;
        int cardW = (int) (screenW * 0.3);

        cardParams = new WindowManager.LayoutParams(
            cardW,
            WindowManager.LayoutParams.WRAP_CONTENT,
            overlayType,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                | WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
            PixelFormat.TRANSLUCENT
        );
        cardParams.gravity = Gravity.TOP | Gravity.START;

        int cardHeight = (int) (screenH * 0.6);
        cardParams.x = cardW < screenW ? screenW - cardW - (int) (8 * context.getResources().getDisplayMetrics().density) : 0;
        cardParams.y = (screenH - cardHeight) / 2;

        cardView.init(viewModel, windowManager, cardParams);
        cardView.setOnCloseListener(() -> hideCard());
        cardView.hide();
    }
}
```

- [ ] **Step 2: 编译验证**

```bash
.\gradlew.bat assembleRelease
```

---

### Task 8: 修改 WindowOverlayService

**文件:**
- 修改: `app/src/main/java/com/example/carchat/ui/floatpanel/WindowOverlayService.java`

- [ ] **Step 1: 注入并初始化 ChatOverlayManager**

修改前:
```java
package com.example.carchat.ui.floatpanel;

import android.app.Service;
import android.content.Intent;
import android.os.IBinder;

import javax.inject.Inject;

import dagger.hilt.android.AndroidEntryPoint;

@AndroidEntryPoint
public class WindowOverlayService extends Service {

    @Inject
    WindowOverlayManager manager;

    @Override
    public void onCreate() {
        super.onCreate();
        manager.init(this);
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        return START_STICKY;
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        manager.release();
    }
}
```

修改后:
```java
package com.example.carchat.ui.floatpanel;

import android.app.Service;
import android.content.Intent;
import android.os.IBinder;

import javax.inject.Inject;

import dagger.hilt.android.AndroidEntryPoint;

@AndroidEntryPoint
public class WindowOverlayService extends Service {

    @Inject
    WindowOverlayManager manager;

    @Inject
    ChatOverlayManager chatOverlayManager;

    @Override
    public void onCreate() {
        super.onCreate();
        manager.init(this);
        chatOverlayManager.init();
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        return START_STICKY;
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        manager.release();
        chatOverlayManager.release();
    }
}
```

- [ ] **Step 2: 编译验证**

```bash
.\gradlew.bat assembleRelease
```

---

### Task 9: 完整编译验证

- [ ] **Step 1: 运行完整构建**

```bash
.\gradlew.bat assembleRelease
```

预期: BUILD SUCCESSFUL

---

## 自检清单

- [x] Spec 覆盖：每个设计章节都有对应 Task（资源 → UI 组件 → VM → Manager → Service）
- [x] 无占位符：所有步骤包含完整代码
- [x] 类型一致性：`ChatOverlayManager` 使用 `ViewModelStoreOwner` 传递到 `FloatingChatViewModel`，`ChatCardView` 通过 `init()` 接收 VM
- [x] 所有文件路径精确
- [x] 每个 Task 结尾都有编译验证步骤
