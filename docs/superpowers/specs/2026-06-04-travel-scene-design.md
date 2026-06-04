# 旅行场景 — 设计文档

## 概述

LLM 自然语言理解旅行/露营场景，自动联动：大床房模式（前排躺平+后排收起）、吸顶屏、蓝色呼吸氛围灯、白噪音，并口头询问是否设日出闹钟。

## 触发方式

纯自然语言理解。LLM 识别用户提到露营、星空、户外休息等场景时触发。

## 新增 VehicleState 字段

| 字段 | 类型 | 默认值 | 说明 |
|---|---|---|---|
| `ceilingScreenOn` | boolean | false | 吸顶屏开关 |
| `ambientColor` | String | "off" | 氛围灯颜色: off/red/blue/green/purple/yellow/white |
| `ambientMode` | String | "static" | 氛围灯模式: static/breathing/gradient |
| `soundEffect` | String | "off" | 当前音效: off/white_noise/rain/ocean/stream/birdsong |
| `rearLeftSeatState` | String | "标准" | 左后座椅: 标准/收起 |
| `rearRightSeatState` | String | "标准" | 右后座椅: 标准/收起 |

均按现有模式：getter/setter 加 `markChanged` + `notifyStateChanged`。

## 新增 Executor（3 个）

### 1. CeilingScreenControlExecutor

**工具名:** `ceiling_screen_control`  
**描述:** 控制吸顶屏开关  
**参数:** `action` (string, enum: ["on", "off"])  
**行为:** `state.setCeilingScreenOn(action.equals("on"))`

### 2. AmbientLightControlExecutor

**工具名:** `ambient_light_control`  
**描述:** 控制氛围灯颜色和模式  
**参数:**
- `color` (string, enum: ["off", "red", "blue", "green", "purple", "yellow", "white"]) — 可选
- `mode` (string, enum: ["static", "breathing", "gradient"]) — 可选

两个参数均可选，不传则保持当前值。  
**行为:** 读 color 写 `setAmbientColor`，读 mode 写 `setAmbientMode`

### 3. SoundEffectExecutor

**工具名:** `sound_effect_control`  
**描述:** 控制车内音效（白噪音等自然声）  
**参数:** `effect` (string, enum: ["off", "white_noise", "rain", "ocean", "stream", "birdsong"])  
**行为:** `state.setSoundEffect(effect)`

## 修改的 Executor

### SeatControlExecutor 扩展

- `position` 枚举追加: `"rear_left"`, `"rear_right"`, `"rear_all"`
- `action` 枚举追加: `"fold"`, `"unfold"`
- `fold` / `unfold` 写后排状态字段 `rearLeftSeatState` / `rearRightSeatState`

## 系统提示词

在 `buildSystemPrompt()` 中追加：

```
【旅行场景规则】
当用户提到露营、星空、户外休息等场景时，你必须：
1. 调用 seat_control(position="driver", action="flatten") + seat_control(position="passenger", action="flatten") 前排躺平
2. 调用 seat_control(position="rear_all", action="fold") 后排收起（大床房模式）
3. 调用 ceiling_screen_control(action="on") 打开吸顶屏
4. 调用 ambient_light_control(color="blue", mode="breathing") 蓝色呼吸氛围灯
5. 调用 sound_effect_control(effect="white_noise") 白噪音
执行完成后用温暖语气告知用户已完成，并询问是否需要设明早日出闹钟。
（闹钟口头确认即可，无需调用工具）
```

## 文件清单

| 文件 | 操作 | 内容 |
|---|---|---|
| `VehicleState.java` | 修改 | 新增 6 个字段 + getter/setter |
| `CeilingScreenControlExecutor.java` | 新建 | 吸顶屏开关 |
| `AmbientLightControlExecutor.java` | 新建 | 氛围灯颜色+模式 |
| `SoundEffectExecutor.java` | 新建 | 自然音效控制 |
| `SeatControlExecutor.java` | 修改 | 后排 position + fold/unfold |
| `ToolModule.java` | 修改 | 注册 3 新工具 + 更新 seat_control schema |
| `FunctionCallUseCase.java` | 修改 | 系统提示词追加旅行规则 |
