# 聊天界面打字等待状态设计

**日期**: 2026-05-15
**主题**: 消息列表末尾 Lottie 打字指示器

## 背景

当前 ChatFragment 在调用大模型 API 时没有视觉反馈。`isLoading` LiveData 仅禁用发送按钮，用户无法感知系统正在处理请求。需要在消息列表末尾增加一个 assistant 角色的"正在输入"动画占位气泡。

## 目标

- 用户发送消息后，消息列表末尾立即显示跳动圆点动画
- 收到第一个 SSE delta 时自动消失，替换为正常 assistant 消息
- 错误发生时自动消失
- 动画流畅、风格统一、无内存泄漏

## 方案选择

采用 **Lottie 方案（方案 C）**：

- 使用 Airbnb Lottie 库播放 JSON 矢量动画
- 动画效果最专业，支持任意复杂度的矢量动画
- 圆点颜色/大小可在 JSON 中精确控制，与 UI 主题保持一致
- 动画由设计师导出 JSON，开发零代码绘制

## 架构变更

### 1. 依赖

`app/build.gradle.kts` 新增：

```kotlin
implementation("com.airbnb.android:lottie:6.4.1")
```

### 2. Lottie 资源

- 路径：`app/src/main/res/raw/typing_indicator.json`
- 内容：3 个灰色圆点（`#9E9E9E`），依次上下跳动（Y 轴位移 -6dp），循环周期 900ms
- 尺寸：视图宽高 40dp × 24dp

### 3. 数据层（Message 复用）

复用现有 `Message` 模型，新增判定逻辑：

- `contentType == "typing"` 表示当前为 typing indicator 消息
- `role = "assistant"`
- `content = ""`
- `streaming = true`（便于复用现有 streaming 判断逻辑）

`ChatViewModel.sendMessage()` 时序：

1. 用户点击发送 → 用户消息加入列表
2. **立即插入 typing indicator 消息**（`contentType="typing"`）
3. 调用 `SendMessageUseCase.execute()`
4. `onStreamContent("first delta")` → **移除 typing indicator**，创建正常 assistant placeholder
5. `onComplete` / `onError` → 确保 typing indicator 已移除

### 4. Adapter 层

新增 `TYPE_TYPING = 4`：

| ViewType | 值 | 场景 |
|---|---|---|
| TYPE_TEXT_USER | 0 | 用户文字消息 |
| TYPE_TEXT_ASSISTANT | 1 | 助手文字消息 |
| TYPE_IMAGE | 2 | 图片消息 |
| TYPE_FILE | 3 | 文件消息 |
| **TYPE_TYPING** | **4** | **打字指示器** |

`getItemViewType()` 逻辑：

```java
if ("typing".equals(contentType)) return TYPE_TYPING;
// 原有逻辑不变
```

`onCreateViewHolder()` 新增分支 inflate `R.layout.item_typing_indicator`。

`onBindViewHolder()` 中：

```java
case TYPE_TYPING:
    ((TypingViewHolder) holder).bind();
    break;
```

### 5. ViewHolder

```java
static class TypingViewHolder extends RecyclerView.ViewHolder {
    private final LottieAnimationView lottieView;

    TypingViewHolder(View itemView) {
        super(itemView);
        lottieView = itemView.findViewById(R.id.lottieTyping);
    }

    void bind() {
        lottieView.setAnimation(R.raw.typing_indicator);
        lottieView.setRepeatCount(LottieDrawable.INFINITE);
        lottieView.playAnimation();
    }

    void cancelAnimation() {
        if (lottieView != null) {
            lottieView.cancelAnimation();
        }
    }
}
```

### 6. 布局 `item_typing_indicator.xml`

```xml
<FrameLayout>
    <!-- 圆角背景，与 assistant 消息背景一致 -->
    <LinearLayout
        android:background="@drawable/bg_assistant_bubble"
        android:padding="12dp">
        
        <com.airbnb.lottie.LottieAnimationView
            android:id="@+id/lottieTyping"
            android:layout_width="40dp"
            android:layout_height="24dp"
            app:lottie_autoPlay="false"
            app:lottie_loop="true" />
    </LinearLayout>
</FrameLayout>
```

左对齐（`layout_gravity="start"`），与 assistant 消息保持一致。

### 7. 生命周期与内存管理

- `MessageAdapter.onViewRecycled(TypingViewHolder)` 中调用 `cancelAnimation()`
- `TypingViewHolder` 在 `onViewDetachedFromWindow` 时取消动画
- 防止 RecyclerView 滚动时离屏动画持续运行导致内存/CPU 浪费

### 8. ChatFragment 变更

无需额外逻辑。现有 `viewModel.getMessages()` 观察已覆盖 typing indicator 的插入与移除。

## 数据流时序

```
用户点击发送
  ↓
ChatViewModel.sendText()
  ├── messages.add(userMsg)              // 用户消息
  ├── messages.add(typingIndicatorMsg)   // 占位动画
  ├── messages.setValue(current)         // UI 刷新
  ↓
SendMessageUseCase.execute()
  ↓
API 响应 onStreamContent("H")
  ├── 移除 typingIndicatorMsg
  ├── 创建 assistant placeholder
  ├── messages.setValue(current)
  ↓
后续 onStreamContent / onComplete / onError
  └── 正常流程
```

## 错误处理

- `onError` 时：遍历消息列表，移除 `contentType == "typing"` 的消息
- 网络超时：typing indicator 持续显示直到 `onError` 触发移除
- 快速连续发送：第二次发送时若 typing indicator 已存在，不再重复添加

## 兼容性

- Lottie 6.4.1 支持 minSdk 21（项目 minSdk 31，完全兼容）
- JSON 动画矢量渲染，不占用额外图片资源
- 动画帧率由 Lottie 引擎控制，与系统刷新率同步

## 测试要点

- 发送消息后列表末尾立即出现 typing indicator
- 收到第一个 delta 时 typing indicator 消失，出现 assistant 消息
- onError 时 typing indicator 消失
- RecyclerView 快速上下滚动时无动画泄漏/卡顿
- 会话切换后 typing indicator 不残留

## 相关文件

- `app/build.gradle.kts` — 添加 Lottie 依赖
- `app/src/main/res/raw/typing_indicator.json` — Lottie 动画资源
- `app/src/main/res/layout/item_typing_indicator.xml` — 布局
- `app/src/main/java/com/example/carchat/ui/chat/MessageAdapter.java` — 新增 TYPE_TYPING 与 ViewHolder
- `app/src/main/java/com/example/carchat/ui/chat/ChatViewModel.java` — 插入/移除 typing 消息逻辑
- `app/src/main/res/drawable/bg_assistant_bubble.xml` — assistant 消息背景（复用或新建）
