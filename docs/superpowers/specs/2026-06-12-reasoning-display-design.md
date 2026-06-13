# 大模型思考过程展示设计

## 背景

当前聊天链路中，`ArkApiService` 会把 `response.output_text.delta` 和 `response.reasoning_summary_text.delta` 都转发到同一个 `onStreamContent(delta)` 回调。这样会导致思考摘要和最终回复混在一起显示，也可能进入最终回复内容，从而被 TTS 播报。

用户希望在主聊天和悬浮窗中展示大模型思考过程，但思考过程必须与最终回复分开展示，并且只有最终回复可以触发 TTS。

## 目标

- 主聊天和悬浮窗都展示思考过程。
- 思考过程和最终回复显示在同一个助手气泡内，但上下分区展示。
- 生成中思考区域默认展开；最终回复完成后自动折叠。
- 用户可以手动展开或折叠思考区域。
- 思考过程不保存历史，只在本次页面内存消息中展示。
- 没有真实思考内容时，仍展示“正在思考...”占位。
- 思考内容最多保留最近 1000 字，避免撑爆 UI。
- 请求失败时移除思考区域，只显示错误提示。
- TTS 只播报最终回复，不播报思考过程。
- 设置页新增“显示思考过程”开关，默认开启。
- 关闭开关时，不请求 thinking/reasoning，避免浪费 token。

## 非目标

- 不展示完整思维链，只展示服务端返回的 reasoning summary / 思考摘要。
- 不修改 Room 数据库结构。
- 不把思考内容持久化到历史消息。
- 不改变现有工具透明度、车控自动弹窗、视频搜索卡片的业务语义。

## 交互设计

助手气泡内部拆成两个区域：上方为思考区域，下方为最终回复区域。

生成中：

```text
助手气泡
┌─────────────────────┐
│ ▼ 正在思考...        │
│ 正在分析用户意图...   │
│                     │
│ ─────────────────   │
│ 好的，已为你打开空调。 │
└─────────────────────┘
```

完成后自动折叠：

```text
助手气泡
┌─────────────────────┐
│ ▶ 已思考 3 秒        │
│ ─────────────────   │
│ 好的，已为你打开空调。 │
└─────────────────────┘
```

具体规则：

- 请求开始后，如果“显示思考过程”开启，助手占位消息显示思考区域。
- 没有收到真实 reasoning delta 时，展示默认占位文案。
- 收到 reasoning delta 后，追加到思考内容。
- 思考内容超过 1000 字时，保留最近内容，并在前面加“...已省略较早的思考内容”。
- 收到最终回复 delta 后，最终回复区域正常流式显示。
- 请求完成后，思考区域自动折叠，标题显示“已思考 X 秒”。
- 用户点击思考标题可展开或折叠。
- 请求失败时，移除思考区域，只显示错误提示。

## 设置设计

设置页新增开关：

```text
显示思考过程：开启 / 关闭
```

规则：

- 默认开启。
- 开启时：请求模型返回 reasoning summary，并展示思考区域。
- 关闭时：`thinking` 维持 disabled，不请求思考内容，不展示思考区域。
- 主聊天和悬浮窗共用该设置。

## 数据流设计

SSE 事件分流：

```text
Ark SSE
├─ response.reasoning_summary_text.delta
│  └─ ArkApiService.onReasoningContent(delta)
│     └─ ViewModel 更新当前 assistant 消息的 reasoningContent
│        └─ Adapter 刷新同一个助手气泡的思考区域
│
└─ response.output_text.delta
   └─ ArkApiService.onStreamContent(delta)
      └─ ViewModel 更新当前 assistant 消息的 content
         └─ Adapter 刷新同一个助手气泡的最终回复区域
```

关键约束：

- `response.reasoning_summary_text.delta` 不再进入 `onStreamContent(delta)`。
- `Message.content` 只包含最终回复。
- `Message.reasoningContent` 只作为内存态 UI 字段，不保存数据库。
- `onComplete(fullMessage)` 中的 `fullMessage.getContent()` 仍然只有最终回复。
- TTS 只读取 `Message.content`。

## 技术设计

### ChatRequest

根据“显示思考过程”设置控制 `thinking` 字段：

- 开启：请求 reasoning summary。
- 关闭：保持 disabled。

具体字段值以后续 Ark Responses API 实际支持为准；实现时优先使用当前项目已有 `thinking` 字段扩展，不切换 `/responses` 端点。

### ArkApiService

新增回调：

```java
default void onReasoningContent(String delta) {}
```

分流规则：

- `response.output_text.delta` -> `onStreamContent(delta)`。
- `response.reasoning_summary_text.delta` -> `onReasoningContent(delta)`。
- 其他 reasoning 生命周期事件只用于状态判断或忽略，不进入最终回复。

### FunctionCallUseCase / ChatRepository

- 请求前读取 `ApiKeyManager.isReasoningDisplayEnabled(context)`。
- 构造 `ChatRequest` 时根据设置打开或关闭 thinking/reasoning。
- 透传 `onReasoningContent(delta)` 到上层 ViewModel。
- 工具调用总结轮也使用同样的分流规则。

### Message

新增内存态字段：

- `reasoningContent`
- `reasoningExpanded`
- `reasoningFinished`
- `reasoningStartTime`
- `reasoningDurationMs`

这些字段只影响 UI，不参与 Room 持久化。

### ChatViewModel / FloatingChatViewModel

- 发送消息后创建助手占位时初始化思考状态。
- `onReasoningContent(delta)` 更新当前 streaming assistant 消息的思考区域。
- `onStreamContent(delta)` 更新同一条消息的最终回复内容。
- `onComplete(fullMessage)` 设置思考完成、记录耗时、自动折叠。
- `onError(error)` 移除思考区域并显示错误。
- `onVideoSearch(keyword)` 清理 typing 和思考状态，插入视频搜索卡片。
- TTS 仍只在最终回复完成后触发。

### MessageAdapter

- 助手文本气泡增加思考区域布局。
- 思考区域包含标题、展开图标、内容区、分割线。
- 点击标题切换 `reasoningExpanded`。
- 最终回复区域继续使用现有 Markdown 渲染。

## 边界场景

### 没有 reasoning delta

生成中显示“正在思考...”占位。完成后折叠显示“已思考 X 秒”。展开时可显示“本次没有返回详细思考摘要。”。

### 请求失败

移除思考区域，只显示错误提示。思考内容不保存。

### 视频搜索

如果触发 `[VIDEO_SEARCH:关键词]`：

- 清理 typing 和思考状态。
- 插入视频搜索卡片。
- TTS 只播报“已为您找到以下视频结果”。

### 工具调用

- 工具调用前后的 reasoning delta 都更新当前助手气泡的思考区域。
- 工具执行过程仍走现有工具透明度逻辑。
- 工具结果不混入思考文本。

### 车控自动弹窗

- 车控属性变化仍触发车控面板弹出。
- 思考展示不影响车控面板的多字段逐个高亮逻辑。

### TTS

- `reasoningContent` 不进入 `mLastAssistantText`。
- `reasoningContent` 不进入 `VoiceKitManager.tts().startPlay()`。
- 只有最终 `Message.content` 可播报。

## 验证计划

提交前必须运行：

```powershell
.\gradlew.bat assembleRelease
```

建议补充测试：

- `ArkApiService`：reasoning delta 不进入 output content。
- `ChatViewModel`：reasoning 更新不触发 `mLastAssistantText`。
- `FloatingChatViewModel`：reasoning 不触发 TTS。
- `Message`：思考内容超过 1000 字时截断。
- 设置关闭时：请求 thinking disabled，UI 不展示思考区域。

## 风险与缓解

- Ark reasoning 参数可能需要按实际 API 支持调整：实现时只扩展现有 `ChatRequest.thinking`，不切换 API 端点。
- 主聊天和悬浮窗共用 `MessageAdapter`，UI 改动需要确保两处都兼容。
- 当前单元测试存在既有 executor 缺失导致完整测试编译失败，最终以 `assembleRelease` 作为提交门槛。
