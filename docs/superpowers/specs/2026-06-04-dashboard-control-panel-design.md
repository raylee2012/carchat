# 控制面板补全 — 设计文档

## 概述

将 VehicleState 中尚未在控制面板展示的字段补充到现有 4 个 Tab 中（Power/Doors/Comfort/Lights），不涉及迷你浮动面板改动。所有切换操作调用已有 Executor，无需新建后端代码。

## 现有 Tab 结构与新增内容

### Power Tab（电量/续航/胎压）

**新增：ECO 模式**

| 项目 | 说明 |
|---|---|
| UI 类型 | 文本 + 切换按钮 |
| 读取 | `vehicleState.isEcoMode()` |
| 显示 | `"ECO 节能"` 或 `"标准模式"` |
| 切换 | 调用 `SetDriveModeExecutor` 切换 eco/normal |

### Doors Tab（车门 + 车窗）

**新增 A：雨刷控制**

| 项目 | 说明 |
|---|---|
| UI 类型 | 前雨刷下拉 + 后雨刷下拉 |
| 读取 | `vehicleState.getWiperText(0)` / `getWiperText(1)` |
| 选项 | `关闭` / `低速` / `高速` / `自动` |
| 切换 | 调用 `wiper_control` 工具 |

**新增 B：后视镜控制**

| 项目 | 说明 |
|---|---|
| UI 类型 | 左折叠 Toggle、右折叠 Toggle、左加热 Toggle、右加热 Toggle |
| 读取 | `vehicleState.isLeftMirrorFolded()` 等 |
| 切换 | 调用 `mirror_control` 工具（fold/unfold/heat_on/heat_off） |

### Comfort Tab（空调）

**新增 A：座椅控制**

| 项目 | 说明 |
|---|---|
| UI 类型 | 主驾/副驾各一组 — 位置下拉 + 加热档位（0-3） |
| 后排 | 文本显示：`左后: 标准/收起` `右后: 标准/收起` |
| 读取 | `driverSeatPosition` / `passengerSeatPosition` / `driverSeatHeating` / `passengerSeatHeating` / `rearLeftSeatState` / `rearRightSeatState` |
| 切换 | 调用 `seat_control` 工具 |

**新增 B：吸顶屏**

| 项目 | 说明 |
|---|---|
| UI 类型 | Toggle 开关 |
| 读取 | `vehicleState.isCeilingScreenOn()` |
| 切换 | 调用 `ceiling_screen_control` 工具 |

**新增 C：音效**

| 项目 | 说明 |
|---|---|
| UI 类型 | 下拉选择 |
| 选项 | 关闭 / 白噪音 / 雨声 / 海浪 / 溪流 / 鸟鸣 |
| 读取 | `vehicleState.getSoundEffect()` |
| 切换 | 调用 `sound_effect_control` 工具 |

### Lights Tab（灯光）

**新增：氛围灯**

| 项目 | 说明 |
|---|---|
| UI 类型 | 颜色选择（7 个彩色圆点或下拉）+ 模式分段按钮 |
| 颜色 | off / red / blue / green / purple / yellow / white |
| 模式 | static / breathing / gradient |
| 读取 | `vehicleState.getAmbientColor()` / `vehicleState.getAmbientMode()` |
| 切换 | 调用 `ambient_light_control` 工具 |

## 涉及文件

| 文件 | 操作 | 内容 |
|---|---|---|
| `power_tab.xml` / `PowerTabView.java` | 修改 | 新增 ECO 模式行 |
| `doors_tab.xml` / `DoorsTabView.java` | 修改 | 新增雨刷 + 后视镜行 |
| `comfort_tab.xml` / `ComfortTabView.java` | 修改 | 新增座椅 + 吸顶屏 + 音效行 |
| `lights_tab.xml` / `LightsTabView.java` | 修改 | 新增氛围灯区域 |
| `VehicleControlSheet.java` | 可能修改 | 数据绑定/刷新逻辑 |

## 注意事项

- 保持现有 Material 3 风格
- 各 Tab 用 ScrollView 确保内容溢出可滚动
- 双主题（浅色/深色）适配
- 无需新建 Executor，全部复用已有工具
