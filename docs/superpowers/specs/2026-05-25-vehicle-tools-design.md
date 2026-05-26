# 车辆控制工具扩展设计

## 目标

新增 15 个车辆状态查询及控制工具，删除 1 个旧工具，使大模型可以通过 Function Calling 调用更丰富的车辆功能。

## 工具清单

### 删除

| 工具 | 原因 |
|---|---|
| `query_vehicle_status` | 拆分为电池、续航、胎压、车门 4 个独立工具 |

### 新增查询工具（9 个）

| 工具名 | 描述 | Mock 返回 | 敏感度/模式 |
|---|---|---|---|
| `query_battery_status` | 查询电池电量 | `电量78%` | LOW / SILENT |
| `query_range_status` | 查询剩余续航 | `剩余续航320km` | LOW / SILENT |
| `query_tire_status` | 查询胎压状态 | `胎压正常` | LOW / SILENT |
| `query_door_status` | 查询车门锁定状态 | `主驾车门: 关闭已锁, 副驾车门: 关闭已锁, 左后车门: 关闭已锁, 右后车门: 关闭已锁` | LOW / SILENT |
| `query_window_status` | 查询车窗开关状态 | `主驾车窗: 关闭, 副驾车窗: 关闭, 左后车窗: 关闭, 右后车窗: 关闭` | LOW / SILENT |
| `query_seat_status` | 查询座椅状态 | `主驾座椅: 位置标准, 加热关闭; 副驾座椅: 位置标准, 加热关闭` | LOW / SILENT |
| `query_wiper_status` | 查询雨刷状态 | `前雨刷: 关闭, 后雨刷: 关闭` | LOW / SILENT |
| `query_light_status` | 查询灯光状态 | `近光灯: 关闭, 远光灯: 关闭, 雾灯: 关闭, 示宽灯: 关闭, 车内灯: 关闭, 双闪: 关闭` | LOW / SILENT |
| `query_mirror_status` | 查询后视镜状态 | `左后视镜: 正常, 折叠: 否, 加热: 关闭; 右后视镜: 正常, 折叠: 否, 加热: 关闭` | LOW / SILENT |

### 新增控制工具（6 个）

| 工具名 | 参数 | Mock 返回 | 敏感度/模式 |
|---|---|---|---|
| `door_control` | `position`: driver/passenger/rear_left/rear_right/all<br>`action`: lock/unlock | `已{action} {position}车门` | HIGH / VISIBLE |
| `window_control` | `position`: front_left/front_right/rear_left/rear_right/all<br>`action`: open/close<br>`percentage`: 1-100 | `已{action} {position}车窗 {percentage}%` | HIGH / VISIBLE |
| `seat_control` | `position`: driver/passenger<br>`action`: heating/cooling/move_forward/move_back<br>`value`: 加热档位 0-3 或 移动量 | `已设置{position}座椅{action}为{value}` | HIGH / VISIBLE |
| `wiper_control` | `position`: front/rear<br>`action`: off/low/high/auto | `已设置{position}雨刷为{action}` | HIGH / VISIBLE |
| `light_control` | `light`: low_beam/high_beam/fog/position_lamp/interior/hazard<br>`action`: on/off | `已{action} {light}` | HIGH / VISIBLE |
| `mirror_control` | `side`: left/right/both<br>`action`: fold/unfold/heat_on/heat_off | `已{action} {side}后视镜` | HIGH / VISIBLE |

## 技术模式

遵循现有工具基础设施：

- 所有工具注册在 `ToolModule.provideToolRegistry()`
- 查询工具：无参数，`Tool.Sensitivity.LOW`，`Tool.Mode.SILENT`
- 控制工具：含 JSON Schema 参数定义，`Tool.Sensitivity.HIGH`，`Tool.Mode.VISIBLE`
- 每个工具对应一个 `ToolExecutor` 实现类
- 所有 Executor 预留 `// TODO: 接入真实车控 SDK`

## 共享状态设计

**核心原则：** 控制工具修改状态后，查询工具应返回修改后的值（而非硬编码字符串）。

**方案：** 创建 `VehicleState` 单例，作为所有车辆状态的唯一真实来源。

```
控制工具 → VehicleState.setState(...) → 写入共享状态
查询工具 → VehicleState.getXxxStatus() → 读取共享状态
```

### VehicleState 字段与默认值

| 类别 | 字段 | 默认值 |
|---|---|---|
| 电池 | `battery` | 78 (%) |
| 续航 | `range` | 320 (km) |
| 胎压 | `tirePressure` | "正常" |
| 车门 | `driver/passenger/rearLeft/rearRightDoorLocked` | true (已锁) |
| 车窗 | `frontLeft/Right/rearLeft/RightWindowOpen` | false (关闭) |
| | `frontLeft/Right/rearLeft/RightWindowPercent` | 0 |
| 座椅 | `driver/passengerSeatPosition` | "标准" |
| | `driver/passengerSeatHeating` | 0 (关闭) |
| 雨刷 | `front/rearWiper` | "关闭" |
| 灯光 | `lowBeam/highBeam/fog/positionLamp/interior/hazardLightOn` | false |
| 后视镜 | `left/rightMirrorFolded` | false |
| | `left/rightMirrorHeating` | false |

### VehicleState 方法

对 Executor 暴露简洁的领域方法，封装内部字段：

- `getBattery()` / `setBattery()`
- `getRange()` / `setRange()`
- `getTirePressure()` / `setTirePressure()`
- `getDoorLockStatus()` → 格式化字符串 / `setDoorLocked(position, locked)`
- `getWindowStatus()` → 格式化字符串 / `setWindow(position, open, percentage)`
- `getSeatStatus()` → 格式化字符串 / `setSeatHeating(position, level)` / `setSeatPosition(position, pos)`
- `getWiperStatus()` → 格式化字符串 / `setWiper(position, mode)`
- `getLightStatus()` → 格式化字符串 / `setLight(light, on)`
- `getMirrorStatus()` → 格式化字符串 / `setMirrorFold(side, folded)` / `setMirrorHeating(side, on)`

### 注入方式

所有 Executor 通过构造函数注入 `VehicleState`：

```java
@Inject
public QueryXxxExecutor(VehicleState state) { this.state = state; }
```

`VehicleState` 标注 `@Singleton`，Hilt 自动管理单例生命周期。

## 改动清单

| 文件 | 操作 | 说明 |
|---|---|---|
| `domain/model/VehicleState.java` | 创建 | 共享车辆状态单例 |
| `executors/QueryBatteryStatusExecutor.java` | 创建 | 电池查询 |
| `executors/QueryRangeStatusExecutor.java` | 创建 | 续航查询 |
| `executors/QueryTireStatusExecutor.java` | 创建 | 胎压查询 |
| `executors/QueryDoorStatusExecutor.java` | 创建 | 车门状态查询 |
| `executors/QueryWindowStatusExecutor.java` | 创建 | 车窗状态查询 |
| `executors/QuerySeatStatusExecutor.java` | 创建 | 座椅状态查询 |
| `executors/QueryWiperStatusExecutor.java` | 创建 | 雨刷状态查询 |
| `executors/QueryLightStatusExecutor.java` | 创建 | 灯光状态查询 |
| `executors/QueryMirrorStatusExecutor.java` | 创建 | 后视镜状态查询 |
| `executors/DoorControlExecutor.java` | 创建 | 车门控制 |
| `executors/WindowControlExecutor.java` | 创建 | 车窗控制 |
| `executors/SeatControlExecutor.java` | 创建 | 座椅控制 |
| `executors/WiperControlExecutor.java` | 创建 | 雨刷控制 |
| `executors/LightControlExecutor.java` | 创建 | 灯光控制 |
| `executors/MirrorControlExecutor.java` | 创建 | 后视镜控制 |
| `di/ToolModule.java` | 修改 | 注册 15 个新工具，移除 query_vehicle_status |
| `executors/QueryVehicleStatusExecutor.java` | 删除 | 已拆分 |

共 18 个文件改动（1 创建模型 + 15 创建 Executor + 1 修改 DI + 1 删除）。
