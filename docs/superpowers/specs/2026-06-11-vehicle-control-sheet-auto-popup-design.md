# 浮窗车控面板自动弹出与变化高亮设计

## 目标

当用户在浮窗聊天中通过大模型工具修改车辆控制属性时，不再使用小仪表盘抖动提示，而是自动弹出底部半屏中控面板，并对本次变化的属性做明显但克制的动效反馈。

核心体验：

1. 只有浮窗聊天中的 LLM 工具实际修改 `VehicleState` 后才自动弹出。
2. 同一轮多条车控修改只弹出一次，后续变化只刷新并追加高亮。
3. 变化项使用发光高亮 + 轻微放大回弹。
4. 自动弹出的面板 3 秒后收起，用户触摸面板后取消自动收起。
5. 主聊天页面不触发自动弹出。

## 当前背景

项目已有以下基础能力：

- `VehicleState` 通过 `markChanged(field)` 记录 `lastChangedFields`，并通过 `OnStateChangeListener` 通知 UI。
- `FloatingVehiclePanel` 已监听 `VehicleState` 并刷新小浮窗状态，目前存在仪表盘抖动提示。
- `WindowOverlayManager` 已管理小浮窗和底部 `VehicleControlSheet`，并支持 `showSheet()` / `hideSheet()`。
- `VehicleControlSheet` 已包含动力、舒适、氛围三个区段，对应 `PowerTabView`、`ComfortTabView`、`LightsTabView`。
- `FloatingChatViewModel` 是浮窗聊天的 LLM 工具调用入口。

## 触发范围

自动弹出只在浮窗聊天生效：

```text
浮窗用户发送消息
  -> FloatingChatViewModel 调用 FunctionCallUseCase
  -> LLM 工具执行
  -> Executor 修改 VehicleState
  -> WindowOverlayManager 收集 changed fields
  -> 弹出 VehicleControlSheet 并高亮变化项
```

不触发自动弹出的场景：

- 主聊天页面触发的 LLM 车控修改。
- 用户手动点击中控面板控件修改属性。
- 查询类工具只读取状态，没有实际修改 `VehicleState`。
- 普通音乐、导航等非中控面板展示范围内的变化，除非已有明确字段映射。

## 自动展示上下文

新增一个浮窗专用的“自动展示上下文”，用于区分 LLM 工具修改和用户手动修改。

建议由 `WindowOverlayManager` 暴露以下能力：

```java
beginAutoShowVehicleChanges();
endAutoShowVehicleChanges();
```

`FloatingChatViewModel` 在浮窗发送消息进入 LLM 流程时调用 `beginAutoShowVehicleChanges()`，在以下路径调用 `endAutoShowVehicleChanges()`：

- `onComplete`
- `onError`
- `onVideoSearch`
- 其他提前结束或取消路径

在上下文开启期间，`WindowOverlayManager` 才响应 `VehicleState` 的变化并自动弹出中控面板。上下文关闭后，继续保留 UI 刷新，但不自动弹出。

## 多指令合并

为避免多条工具连续修改导致面板重复弹出，使用短时间合并机制：

- 合并窗口：`400ms`。
- 每次监听到 `VehicleState` 变化时读取 `getLastChangedFields()` 并合并到待展示集合。
- 每次新变化都会重置 400ms 延迟任务。
- 延迟任务触发后：
  - 如果面板未打开，则弹出一次底部中控面板。
  - 如果面板已打开，则只刷新并执行新增变化项高亮。
  - 自动收起计时重新开始。

面板已经打开时，不重复执行弹出动画，只做内容刷新和变化项高亮。

## 面板弹出行为

复用现有底部半屏 `VehicleControlSheet`：

- 进入动画：`translationY: sheetHeight -> 0`。
- 时长：约 `260ms`。
- 插值器：`DecelerateInterpolator`。
- 遮罩：复用现有半透明 mask。
- 手动关闭：继续支持点击遮罩或关闭按钮。

当前 `WindowOverlayManager.showSheet()` 已具备底部弹出能力，设计上只需要增加“自动弹出原因”和自动收起管理，不需要另建新面板。

## 自动收起

自动弹出的面板默认 3 秒后收起：

- 自动弹出后启动 `3000ms` 自动收起任务。
- 如果 3 秒内没有用户触摸面板，则调用 `hideSheet()`。
- 如果用户触摸面板内容区域，则取消本次自动收起，面板保持打开。
- 如果新一批 LLM 变化到来，并且面板仍处于自动弹出状态，则重置 3 秒计时。
- 如果面板是用户手动打开的，不启动强制自动收起。

关闭面板时需要清理：

- 待高亮字段集合。
- 400ms 合并任务。
- 3 秒自动收起任务。
- 自动弹出状态标记。

## 变化项动效

去掉 `FloatingVehiclePanel` 的仪表盘抖动，改为面板内局部变化反馈。

变化项动效：

- 目标控件或所在行背景发光高亮。
- 同时执行轻微放大回弹：`scale 1.00 -> 1.04 -> 1.00`。
- 动画时长：`450-600ms`。
- 高亮颜色：使用 `primary` 的浅透明态，适配日夜主题。
- 动画结束后恢复原背景，避免长期抢占视觉。

数值类属性：

- 电量、续航等继续使用现有 `VehicleGaugeView.animateProgress()`。
- 温度等普通文本先只做所在行高亮，不新增复杂数字滚动。

开关/选项类属性：

- 高亮对应行或 segment 容器。
- 例如 `acOn` 高亮“空调开关”，`ambientColor` 高亮“氛围灯颜色”。

## 字段映射

首版只映射当前底部中控面板可见字段。

### 动力区

| VehicleState 字段 | 高亮目标 |
|---|---|
| `battery` | 电量仪表/电量行 |
| `range` | 续航文本 |
| `tirePressure` | 胎压文本 |
| `ecoMode` | 驾驶模式 segment |

### 舒适区

| VehicleState 字段 | 高亮目标 |
|---|---|
| `acOn` | 空调开关行 |
| `acTemperature` | 温度行 |
| `acMode` | 模式 segment |
| `acFanSpeed` | 风量 segment |
| `acAirflow` | 风向行，如当前 UI 已展示 |
| `seatHeating_driver` | 主驾加热 segment |
| `seatHeating_passenger` | 副驾加热 segment |
| `seatPosition_driver` | 主驾座椅行，如当前 UI 已展示 |
| `seatPosition_passenger` | 副驾座椅行，如当前 UI 已展示 |

### 氛围区

| VehicleState 字段 | 高亮目标 |
|---|---|
| `ceilingScreenOn` | 吸顶屏 segment |
| `soundEffect` | 音效 segment |
| `ambientColor` | 氛围灯颜色 segment |
| `ambientMode` | 氛围灯模式 segment |

未映射字段不会触发高亮；如果本批变化没有任何可见字段，不自动弹出面板。

## 组件改动

### `FloatingVehiclePanel`

- 移除或停止调用仪表盘抖动方法。
- 保留小浮窗基础刷新、文本淡入淡出、颜色提示。

### `WindowOverlayManager`

- 监听 `VehicleState` 变化。
- 管理浮窗 LLM 自动展示上下文。
- 合并本轮变化字段。
- 弹出 `VehicleControlSheet`。
- 管理自动收起和用户触摸取消。

### `FloatingChatViewModel`

- 在浮窗 LLM 请求开始时开启自动展示上下文。
- 在完成、错误、视频搜索等结束路径关闭上下文。

### `VehicleControlSheet`

- 增加接收变化字段的方法，例如：

```java
highlightChangedFields(List<String> fields);
```

- 将变化字段分发给动力、舒适、氛围三个区段。

### `PowerTabView` / `ComfortTabView` / `LightsTabView`

- 建立字段到行/控件的映射。
- 提供 `highlightChangedFields(List<String> fields)`。
- 刷新后执行局部高亮回弹动画。

## 测试策略

优先增加可单测的纯逻辑：

- 合并多个字段变化后只触发一次展示。
- 已打开面板时，新变化只追加高亮，不重复弹出。
- 退出浮窗 LLM 自动展示上下文后，手动变化不触发自动弹出。
- 用户触摸面板后取消自动收起。

如果 `WindowOverlayManager` 因 Android `WindowManager` 难以直接单测，可将合并与自动收起状态抽成小型 helper 类进行测试。

手动验证：

1. 打开浮窗聊天。
2. 输入“打开空调并调到 22 度”。
3. 确认底部中控面板只弹出一次。
4. 确认舒适区空调开关和温度行发光高亮并轻微回弹。
5. 不触摸面板，约 3 秒后自动收起。
6. 再次触发后触摸面板，确认不会自动收起。
7. 在主聊天页面触发同类车控修改，确认不自动弹出中控面板。

## 构建验证

功能完成后必须运行：

```powershell
.\gradlew.bat assembleRelease
```

构建通过后才能提交实现代码。

## 不做内容

- 不新增新的车控工具。
- 不改 Ark Responses API 端点。
- 不改变主聊天页面行为。
- 不新增复杂数字滚动动画。
- 不恢复门窗类 SET 工具。
