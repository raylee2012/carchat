# 车辆状态浮窗设计

## 目标

在聊天界面上方显示一个可拖动的车辆状态浮窗，实时反映 VehicleState 中的数据。通过 Toolbar 按钮切换显示/隐藏。

## 架构

```
MainActivity
├── Toolbar 新增车控按钮 (ic_car) → toggle 浮窗
├── chat 内容区 (existing)
└── FloatingVehiclePanel (新增)
    ├── ViewBinding 布局 float_vehicle_panel.xml
    ├── 注入 VehicleState (@Singleton)
    ├── 实现 OnStateChangeListener → state 变化自动刷新
    └── OnTouchListener → 可拖动
```

## 数据流

```
控制 Executor → VehicleState.setState() → notifyStateChanged()
                                               ↓
                              FloatingVehiclePanel.onStateChanged()
                                               ↓
                                      刷新所有 TextView
```

## 视觉风格

- 深色半透明 HUD 风格
- 卡片背景：`#CC1E1E1E`（80% 不透明）
- 标题栏：`#1E1E1E` 实色
- 标签文字：白色 `#FFFFFF` 14sp
- 状态值文字：蓝色 `#0A84FF` 14sp
- 分割线：`#3A3A3C`
- 圆角 12dp，elevation 8dp
- 宽 280dp，每行 48dp 高
- 初始位置右上角，可拖动

## 展示内容清单（25 行）

| 行 | 标签 | 数据来源 |
|---|---|---|
| 1 | 电量 | `VehicleState.getBattery()` |
| 2 | 续航 | `VehicleState.getRange()` |
| 3 | 胎压 | `VehicleState.getTirePressure()` |
| 4-7 | 四门锁状态 | `VehicleState.getDoorLockStatus()` |
| 8-11 | 四窗状态 | `VehicleState.getWindowStatus()` |
| 12-13 | 座椅状态 | `VehicleState.getSeatStatus()` |
| 14-15 | 雨刷状态 | `VehicleState.getWiperStatus()` |
| 16-21 | 六种灯光 | `VehicleState.getLightStatus()` |
| 22-23 | 后视镜 | `VehicleState.getMirrorStatus()` |
| 24 | 空调 | `VehicleState` 需要新增空调状态 |

**注意：** 空调状态当前不在 VehicleState 中，现有 `query_ac_status` 工具直接返回硬编码字符串，需在 VehicleState 中新增空调字段。

## VehicleState 改动

1. 新增 `OnStateChangeListener` 接口：
```java
public interface OnStateChangeListener {
    void onStateChanged();
}
```

2. 新增空调字段：
```java
private boolean acOn = false;
private int acTemperature = 24;
private String acMode = "auto";
private int acFanSpeed = 3;
```

3. 每个 setter 末尾调用 `notifyStateChanged()`

4. 重写 `getDoorLockStatus()` 等方法，返回**已拆分的逐行状态**而非一整条格式化字符串，供浮窗按行展示。或新增逐行 getter 方法。

**设计决策：** 不破坏现有格式化方法（已被查询 Executor 使用），新增逐行 getter 方法供浮窗调用：

| 新增方法 | 返回 |
|---|---|
| `getBatteryText()` | `"电量 78%"` |
| `getRangeText()` | `"续航 320km"` |
| `getTireText()` | `"胎压 正常"` |
| `getDoorText(int index)` | `"主驾车门 关闭已锁"` ... |
| `getWindowText(int index)` | `"主驾车窗 关闭"` ... |
| `getSeatText(int index)` | `"主驾座椅 位置标准"` ... |
| `getWiperText(int index)` | `"前雨刷 关闭"` ... |
| `getLightText(int index)` | `"近光灯 关闭"` ... |
| `getMirrorText(int index)` | `"左后视镜 正常"` ... |
| `getAcText()` | `"空调 24°C 自动模式"` |

## 改动清单

| 文件 | 操作 | 说明 |
|---|---|---|
| `domain/model/VehicleState.java` | 修改 | 新增 Listener、空调字段、逐行 getter |
| `res/layout/float_vehicle_panel.xml` | 创建 | 浮窗布局 |
| `res/drawable/ic_car.xml` | 创建 | Toolbar 车控图标 |
| `ui/floatpanel/FloatingVehiclePanel.java` | 创建 | 浮窗控制器 |
| `ui/MainActivity.java` | 修改 | 加 Toolbar 按钮、初始化浮窗 |
| `res/layout/activity_main.xml` | 修改 | 加 Toolbar + 浮窗容器 |

## 测试

- `VehicleStateTest` 新增：逐行 getter 测试、空调默认值测试、listener 通知测试
- `FloatingVehiclePanelTest`：验证浮窗数据绑定正确性
