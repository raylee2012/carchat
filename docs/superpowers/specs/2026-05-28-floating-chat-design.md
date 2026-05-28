# 浮窗对话功能设计文档

## 概述

在 App 退到后台时，提供一个浮窗对话入口。用户可通过语音或文字与助手交互，对话不保存历史记录，与车辆控制面板独立共存。

## 一、组件总览

### 新增文件（6 个）

| 文件 | 职责 |
|---|---|
| `ui/floatpanel/ChatOverlayManager.java` | 管理气泡+卡片的 WindowManager 生命周期，状态机，前后台检测 |
| `ui/floatpanel/ChatBubbleView.java` | 自定义 View，56dp 圆形气泡（麦克风图标，可拖动吸边） |
| `ui/floatpanel/ChatCardView.java` | 自定义 View，对话卡片容器（RecyclerView + 输入栏） |
| `ui/floatpanel/FloatingChatViewModel.java` | 纯内存 ViewModel，管理消息列表、发送逻辑，不入库 |
| `res/layout/view_chat_bubble.xml` | 气泡布局 |
| `res/layout/view_chat_card.xml` | 卡片布局 + 输入栏 |

### 修改文件（1 个）

| 文件 | 改动 |
|---|---|
| `WindowOverlayService.java` | `onCreate` 中初始化 ChatOverlayManager，`onDestroy` 中释放 |

### 架构图

```
WindowOverlayService (START_STICKY)
├── WindowOverlayManager (现有，车辆控制，不变)
│   ├── FloatingVehiclePanel (280dp 卡片，右上角)
│   ├── MaskView (遮罩)
│   └── VehicleControlSheet (底部控制页)
│
└── ChatOverlayManager (新增，浮窗对话)
    ├── ChatBubbleView (56dp 圆形，左侧边缘)
    └── ChatCardView (30% 宽，右侧居中，可拖动)
        ├── RecyclerView (消息列表)
        ├── 输入栏 (EditText + 语音按钮 + 发送按钮)
        └── FloatingChatViewModel
              └── FunctionCallUseCase → ArkApiService
                   ↑
            ProcessLifecycleOwner
            onStop → showBubble
            onStart → hideAll
```

### 浮窗间关系

- 对话浮窗与车辆控制面板：**互不关联，独立共存**
- 气泡在左侧边缘（56dp），车辆面板在右上角（280dp），不重叠
- 两者可同时可见、同时交互

---

## 二、生命周期与状态机

### 状态图

```
                         ProcessLifecycleOwner.onStop()
  ┌──────────┐    (App 退到后台)    ┌───────────────┐
  │  HIDDEN   │ ──────────────────→ │ BUBBLE_SHOWN   │
  │ (前台,无浮窗)│ ←────────────────── │ (气泡浮在边缘)   │
  └──────────┘   ProcessLifecycleOwner.onStart()  └───────┬───────┘
       ↑              (App 回到前台)            │ 点击气泡  │ 关闭卡片
       │                                        ↓           │
       │                        ┌───────────────┐          │
       │                        │  CARD_SHOWN    │ ←────────┘
       └────────────────────────│ (对话卡片展开)  │
           onStart()            └───────────────┘
          (回到前台,隐藏全部)
```

- `HIDDEN`：App 在前台，无浮窗
- `BUBBLE_SHOWN`：App 退到后台，56dp 圆形气泡出现在屏幕左侧边缘
- `CARD_SHOWN`：点击气泡后展开对话卡片（30% 宽，右侧垂直居中）

### 前后台检测

使用 `ProcessLifecycleOwner`（AndroidX Lifecycle）：
- `onStop`：所有 Activity 不可见 → 后台 → 显示气泡
- `onStart`：任一 Activity 可见 → 前台 → 隐藏所有浮窗

### 服务重启

`WindowOverlayService` 是 `START_STICKY`，被系统杀死后自动重建。ChatOverlayManager 在 `onCreate` 中初始化：
- 重建后回到 `HIDDEN` 状态，等待下次 `onStop`
- 之前的对话消息丢失（纯内存，符合预期）

---

## 三、对话数据流

### 与主界面的差异

| 维度 | 主界面 ChatViewModel | 浮窗 FloatingChatViewModel |
|---|---|---|
| 消息存储 | Room (MessageEntity/SessionEntity) | 纯内存 `MutableLiveData<List<Message>>` |
| 会话 ID | 持久化 sessionId | 一次性 UUID，关闭丢弃 |
| previous_response_id | SessionDao 持久化 | 内存变量，卡片生命周期内有效 |
| 标题更新 | 写入 SessionEntity | 不需要 |
| webSearch | 用户可开关 | 默认 `false`，不可开关 |
| 图片输入 | 支持 | 不支持 |

### 发送流程

```
语音/文字输入
  → FloatingChatViewModel.sendText(text)
    → 创建 user Message，加入内存列表
    → 创建 typing 占位 Message
    → FunctionCallUseCase.execute(sessionId, prevRespId, text, "text", false, callback)
        → ArkApiService.streamChat() → SSE 流式返回
          → onStreamContent(delta) → 追加入内存消息内容
          → onToolCalls → 执行工具 → 递归调用 → 最终文本
          → onComplete(fullMsg) → 替换 typing 占位为最终消息
          → onResponseId(responseId) → 更新 prevRespId
    → TTS 播报回复内容 (IAsrManager.startPlayTts)
```

**关键**：全程不调用 `ChatRepository.saveMessageSync()` 和 `SessionDao` 的任何方法。

### ViewModel 核心结构

```java
public class FloatingChatViewModel extends ViewModel {
    MutableLiveData<List<Message>> messages;
    MutableLiveData<Boolean> isLoading;
    MutableLiveData<String> error;

    String sessionId;
    String previousResponseId;

    FunctionCallUseCase functionCallUseCase;
}
```

---

## 四、UI 组件设计

### 气泡（ChatBubbleView）

- 尺寸：56dp × 56dp 圆形，elevation 8dp
- 背景：主色半透明（#007AFF，90% alpha）
- 图标：`ic_mic.xml`，白色，24dp
- 默认位置：屏幕左侧边缘，垂直居中
- 拖拽：`OnTouchListener` + `ACTION_MOVE` → `updateViewLayout`
- 松手吸边：`snapToEdge()` → 动画滑到最近边缘
- 点击：防抖 300ms → 展开动画，气泡缩小淡出 + 卡片从右侧滑入

### 卡片（ChatCardView）

- 宽度：屏幕宽度 × 30%
- 位置：右侧边缘，垂直居中，距边缘 8dp
- 拖拽：抓住顶部把手（28dp 横条区域）拖动
- 关闭：右上角 ✕ 按钮，收起为气泡

**卡片内部布局**：

```
┌───────────────────────┐
│ ━━━  ⋮  ✕            │  顶部把手 + 关闭按钮
├───────────────────────┤
│                       │
│  ┌──────────────┐     │  助手气泡（浅灰，左对齐）
│  │  助手回复文字  │     │
│  └──────────────┘     │
│         ┌──────────┐  │  用户气泡（蓝色，右对齐）
│         │  用户输入  │  │
│         └──────────┘  │
│                       │
├───────────────────────┤
│ ┌──────────────────┐ │  EditText (minHeight 36dp)
│ │ 输入消息...      │ │
│ └──────────────────┘ │
│        🎤   📤       │  语音按钮 + 发送按钮 (32dp 圆形)
└───────────────────────┘
```

- 消息列表：RecyclerView，复用主界面 MessageAdapter 的 ViewHolder 类型（text + typing + tool_plan），无 image/file
- 语音按钮：长按说话松手发送，与主界面一致的变色交互
- 输入栏：复用主界面的 `bg_input`/`bg_input_focused` 背景

---

## 五、DI 注入

无需新增 Module。所有依赖复用现有 Hilt 注入：
- `ChatOverlayManager`：`@Inject constructor(Context)`，WindowOverlayService 通过 Hilt 获取
- `FloatingChatViewModel`：`@HiltViewModel`，注入 `FunctionCallUseCase`
- `FunctionCallUseCase`、`ArkApiService`、`ToolRegistry`：复用现有 `@Singleton`

---

## 六、边界情况与错误处理

| 场景 | 处理 |
|---|---|
| 浮窗权限未授予 | `canDrawOverlays()` 返回 false → 静默降级，不创建气泡 |
| API Key 未设置 | 输入栏提示 "No API Key" |
| 网络异常 | 消息显示错误 "网络连接失败"，可重试 |
| 主界面正在流式回复，App 退到后台 | 主界面 SSE 不受影响，浮窗新对话独立 |
| 浮窗对话进行中，App 回到前台 | `onStart()` → 强制 `stopRecord()` + `stopPlayTts()` + 移除所有 View，对话丢弃 |
| 快速点击气泡 | 点击防抖 300ms，忽略重复点击 |
| 高灵敏度工具确认框 | 浮窗 RecyclerView 直接复用 `ToolPlanViewHolder`，确认回调通过 `decisionConsumer` 链路处理 |
| 权限丢失 | 下次 `onStop` 时重新检查 `canDrawOverlays()` |
| 服务被系统杀死 | `START_STICKY` 自动重建 → 回到 `HIDDEN` 状态 |

---

## 七、新增资源文件

| 文件 | 内容 |
|---|---|
| `res/layout/view_chat_bubble.xml` | 56dp 圆形 FrameLayout，ic_mic 居中 |
| `res/layout/view_chat_card.xml` | ConstraintLayout：拖拽把手 + RecyclerView + 输入栏 |
| `res/drawable/bg_chat_card.xml` | 卡片背景 shape（圆角 16dp，主题自适应，8dp elevation） |

不需要新 strings/icons（复用 `ic_mic`、`ic_send`、`ic_delete` 等现有资源）。
