# 家人照顾场景 — 设计文档

## 概述

LLM 自然语言驱动家人照顾场景：用户提到"老婆肚子疼"等身体不适时，自动执行座椅加热+躺平、空调避人模式，并询问是否需要导航至附近医院。

## 触发方式

纯自然语言理解，无硬编码关键词。LLM 识别用户提到身体不适（肚子疼、不舒服、难受、生病等）时触发。

## 改动范围（方案 A：扩展已有工具）

### 1. VehicleState 新增字段

```java
// 空调风向，默认 face
private String acAirflow = "face";
// face / feet / face_feet / defrost / avoid_people

public String getAcAirflow() { return acAirflow; }
public void setAcAirflow(String airflow) { ... markChanged + notifyStateChanged ... }
```

`getAcText()` 末尾追加风向描述 `", 风向: {描述}"`。

座椅躺平无需新字段，现有 `passengerSeatPosition` 为 String，直接写入 `"躺平"`。

### 2. SeatControlExecutor 扩展

现有 action 枚举：`heating`, `cooling`, `move_forward`, `move_back`  
新增 2 个：

| action | 行为 |
|---|---|
| `flatten` | `state.setSeatPosition(position, "躺平")` |
| `restore` | `state.setSeatPosition(position, "标准")` |

### 3. VehicleAcControlExecutor 扩展

新增可选参数 `airflow`，读取后写入 `state.setAcAirflow()`。

#### vehicle_ac_control JSON schema 追加

```json
"airflow": {
    "type": "string",
    "enum": ["face", "feet", "face_feet", "defrost", "avoid_people"]
}
```

### 4. QueryLocationExecutor 泛化

当前硬编码搜索 `"充电站"`。改为：

- 新增可选参数 `search_keyword`，默认值 `"充电站"`
- 传给 `AmapApiService.searchNearby(lng, lat, keyword)`
- **仅** `search_keyword = "充电站"` 时自动写入 VehicleState 导航状态
- 其他关键词（如 "医院"）只返回搜索结果文本，由 LLM 决定后续是否调 `navigation`

#### query_location JSON schema 改动

```json
{
  "type": "object",
  "properties": {
    "search_keyword": {
      "type": "string",
      "description": "搜索关键词，例如 充电站、医院、加油站，默认充电站"
    }
  }
}
```

#### AmapApiService 改动

方法签名从 `searchChargingStations(lng, lat)` 改为 `searchNearby(lng, lat, keyword)`。

### 5. 系统提示词

在 `buildSystemPrompt()` 中新增：

```
【家人照顾规则】
当用户提到身体不适（如肚子疼、不舒服、难受、生病等），你必须：
1. 调用 seat_control(position="passenger", action="heating", value=2) 打开副驾座椅加热
2. 调用 seat_control(position="passenger", action="flatten") 副驾座椅躺平
3. 调用 vehicle_ac_control(airflow="avoid_people") 空调切换避人模式
执行完成后用一句话告知用户已完成，然后询问：「需要我帮你导航到附近的医院吗？」
如果用户确认需要，调用 query_location(search_keyword="医院") 查找医院后规划路线。
```

## 文件清单

| 文件 | 操作 | 内容 |
|---|---|---|
| `VehicleState.java` | 修改 | 新增 `acAirflow` 字段 + getter/setter，`getAcText()` 追加风向 |
| `SeatControlExecutor.java` | 修改 | 新增 `flatten` / `restore` 分支 |
| `VehicleAcControlExecutor.java` | 修改 | 新增 `airflow` 参数处理 |
| `QueryLocationExecutor.java` | 修改 | 新增 `search_keyword` 参数，条件性写导航状态 |
| `AmapApiService.java` | 修改 | 方法改为 `searchNearby(lng, lat, keyword)` |
| `ToolModule.java` | 修改 | 更新 3 个工具的 JSON schema |
| `FunctionCallUseCase.java` | 修改 | `buildSystemPrompt()` 追加家人照顾规则 |

## 兼容性

- `seat_control` action 枚举末尾追加，现有调用不受影响
- `vehicle_ac_control` 新增 `airflow` 为可选参数，不传时行为不变
- `query_location` 新增 `search_keyword` 有默认值 `"充电站"`，现有调用不受影响
