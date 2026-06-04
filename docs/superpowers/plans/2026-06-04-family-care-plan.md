# 家人照顾场景 — 实施计划

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** LLM 自然语言驱动家人照顾场景：座椅加热+躺平、空调避人模式、询问导航至医院

**Architecture:** 方案 A — 扩展已有工具（枚举追加+可选参数），0 新文件，7 个修改文件

**Tech Stack:** Java, VehicleState Singleton, ToolExecutor 接口, OkHttp, Gson, Room

---

### Task 1: VehicleState 新增 acAirflow + VehicleAcControlExecutor 处理 airflow

**Files:**
- Modify: `app/src/main/java/com/example/carchat/domain/model/VehicleState.java`
- Modify: `app/src/main/java/com/example/carchat/domain/usecase/executors/VehicleAcControlExecutor.java`

- [ ] **Step 1: VehicleState 新增 acAirflow 字段**

在 `VehicleState.java` 空调区域（line 304 附近）新增：

```java
// 空调风向: face / feet / face_feet / defrost / avoid_people
private String acAirflow = "face";

public String getAcAirflow() { return acAirflow; }
public void setAcAirflow(String acAirflow) {
    markChanged("acAirflow");
    this.acAirflow = acAirflow;
    notifyStateChanged();
}
```

- [ ] **Step 2: VehicleState.getAcText() 追加风向**

修改 `getAcText()` 方法（line 318-328），在返回字符串末尾追加风向：

```java
public String getAcText() {
    String modeDesc;
    switch (acMode) {
        case "cooling": modeDesc = "制冷"; break;
        case "heating": modeDesc = "制热"; break;
        case "ventilation": modeDesc = "通风"; break;
        default: modeDesc = "自动"; break;
    }
    String airflowDesc;
    switch (acAirflow) {
        case "face": airflowDesc = "吹脸"; break;
        case "feet": airflowDesc = "吹脚"; break;
        case "face_feet": airflowDesc = "吹脸+吹脚"; break;
        case "defrost": airflowDesc = "前挡除雾"; break;
        case "avoid_people": airflowDesc = "避人模式"; break;
        default: airflowDesc = "吹脸"; break;
    }
    return String.format("空调 %s, %d\u00b0C, %s, 风量%d档, 风向: %s",
        acOn ? "开启" : "关闭", acTemperature, modeDesc, acFanSpeed, airflowDesc);
}
```

- [ ] **Step 3: VehicleAcControlExecutor 新增 airflow 参数**

在 `VehicleAcControlExecutor.java` 的 `execute()` 方法中，现有 `state.setAcFanSpeed(fan)` 之后新增：

```java
if (args.has("airflow")) {
    state.setAcAirflow(args.get("airflow").getAsString());
}
```

- [ ] **Step 4: 编译验证**

```powershell
.\gradlew.bat :app:compileReleaseJavaWithJavac --no-daemon
```

预期: BUILD SUCCESSFUL

- [ ] **Step 5: Commit**

```powershell
git add app/src/main/java/com/example/carchat/domain/model/VehicleState.java app/src/main/java/com/example/carchat/domain/usecase/executors/VehicleAcControlExecutor.java
git commit -m "feat: VehicleState 新增 acAirflow 风向字段，VehicleAcControlExecutor 支持 airflow 参数"
```

---

### Task 2: SeatControlExecutor 新增 flatten/restore 动作

**Files:**
- Modify: `app/src/main/java/com/example/carchat/domain/usecase/executors/SeatControlExecutor.java`

- [ ] **Step 1: 新增 flatten 和 restore 分支**

在 `SeatControlExecutor.java` 的 `execute()` 方法中，现有 `} else {`（move_forward/move_back 分支）的闭合 `}` 之前，新增两个 else-if：

```java
} else if ("flatten".equals(action)) {
    state.setSeatPosition(position, "躺平");
} else if ("restore".equals(action)) {
    state.setSeatPosition(position, "标准");
} else {
    state.setSeatPosition(position, action.equals("move_forward") ? "前移" + value : "后移" + value);
}
```

完整 `execute()` 方法变为：

```java
@Override
public ToolResult execute(String argumentsJson) throws Exception {
    JsonObject args = gson.fromJson(argumentsJson, JsonObject.class);
    String position = args.get("position").getAsString();
    String action = args.get("action").getAsString();
    int value = args.has("value") ? args.get("value").getAsInt() : 1;

    if ("heating".equals(action)) {
        state.setSeatHeating(position, value);
    } else if ("cooling".equals(action)) {
        state.setSeatHeating(position, 0);
    } else if ("flatten".equals(action)) {
        state.setSeatPosition(position, "躺平");
    } else if ("restore".equals(action)) {
        state.setSeatPosition(position, "标准");
    } else {
        state.setSeatPosition(position, action.equals("move_forward") ? "前移" + value : "后移" + value);
    }

    return new ToolResult(null, "seat_control", ToolResult.Status.SUCCESS,
        "已设置" + position + "座椅" + action + "为" + value);
}
```

- [ ] **Step 2: 编译验证**

```powershell
.\gradlew.bat :app:compileReleaseJavaWithJavac --no-daemon
```

预期: BUILD SUCCESSFUL

- [ ] **Step 3: Commit**

```powershell
git add app/src/main/java/com/example/carchat/domain/usecase/executors/SeatControlExecutor.java
git commit -m "feat: SeatControlExecutor 新增 flatten/restore 座椅躺平动作"
```

---

### Task 3: AmapApiService 泛化为 searchNearby + QueryLocationExecutor 支持关键词

**Files:**
- Modify: `app/src/main/java/com/example/carchat/data/remote/AmapApiService.java`
- Modify: `app/src/main/java/com/example/carchat/domain/usecase/executors/QueryLocationExecutor.java`

- [ ] **Step 1: AmapApiService 方法签名泛化**

将 `AmapApiService.java` 的方法从固定搜充电站改为接受关键词参数：

```java
/* 搜索附近地点，返回 name/distance/address/坐标，无结果返回 null */
@Nullable
public SearchResult searchNearby(double lng, double lat, String keyword, String apiKey) {
    String encodedKeyword;
    try {
        encodedKeyword = java.net.URLEncoder.encode(keyword, "UTF-8");
    } catch (java.io.UnsupportedEncodingException e) {
        encodedKeyword = keyword;
    }
    String url = BASE_URL + "?key=" + apiKey
            + "&location=" + lng + "," + lat
            + "&keywords=" + encodedKeyword
            + "&radius=50000&coordsys=gps&sortrule=distance";

    Request request = new Request.Builder().url(url).get().build();
    try (Response response = client.newCall(request).execute()) {
        if (!response.isSuccessful() || response.body() == null) return null;
        String body = response.body().string();
        JsonObject root = gson.fromJson(body, JsonObject.class);
        if (root == null) return null;
        if (!"1".equals(getJsonString(root, "status"))) return null;
        JsonArray pois = root.getAsJsonArray("pois");
        if (pois == null || pois.size() == 0) return null;
        JsonObject poi = pois.get(0).getAsJsonObject();
        String name = getJsonString(poi, "name");
        String address = getJsonString(poi, "address");
        String distance = getJsonString(poi, "distance");
        String location = getJsonString(poi, "location");
        if (name == null || distance == null) return null;
        double stationLng = lng;
        double stationLat = lat;
        if (location != null && location.contains(",")) {
            String[] parts = location.split(",");
            try {
                stationLng = Double.parseDouble(parts[0]);
                stationLat = Double.parseDouble(parts[1]);
            } catch (NumberFormatException ignored) {}
        }
        int distMeters = 0;
        try { distMeters = Integer.parseInt(distance); } catch (NumberFormatException ignored) {}
        String distText = distMeters >= 1000
                ? String.format("%.1fkm", distMeters / 1000.0)
                : distMeters + "m";
        return new SearchResult(
                name, address != null ? address : "", distText,
                stationLng, stationLat);
    } catch (IOException e) {
        Log.e(TAG, "searchNearby error", e);
        return null;
    }
}
```

重命名内部类 `ChargingStationResult` → `SearchResult`（保持字段不变）：

```java
public static class SearchResult {
    public final String name, address, distance;
    public final double lng, lat;

    public SearchResult(String name, String address, String distance, double lng, double lat) {
        this.name = name;
        this.address = address;
        this.distance = distance;
        this.lng = lng;
        this.lat = lat;
    }
}
```

- [ ] **Step 2: QueryLocationExecutor 支持 search_keyword 参数**

完整重写 `execute()` 方法：

```java
@Override
public ToolResult execute(String argumentsJson) throws Exception {
    Gson gson = new Gson();
    JsonObject args = argumentsJson != null && !argumentsJson.isEmpty()
            ? gson.fromJson(argumentsJson, JsonObject.class)
            : new JsonObject();
    String keyword = args.has("search_keyword")
            ? args.get("search_keyword").getAsString()
            : "充电站";

    if (!locationProvider.isPermissionGranted()) {
        return new ToolResult(null, "query_location",
                ToolResult.Status.ERROR,
                "未授予位置权限，请在系统设置中打开位置权限后重试");
    }
    double[] coords = locationProvider.getLastLocation();
    double lng = coords[0];
    double lat = coords[1];

    String apiKey = ApiKeyManager.getAmapKey(context);
    if (apiKey == null || apiKey.isEmpty()) {
        return new ToolResult(null, "query_location",
                ToolResult.Status.ERROR,
                "未配置高德地图API Key，请在设置页中配置");
    }

    AmapApiService.SearchResult station =
            amapApiService.searchNearby(lng, lat, keyword, apiKey);

    if (station == null) {
        return new ToolResult(null, "query_location",
                ToolResult.Status.SUCCESS,
                "当前位置: " + lng + "," + lat + " · 周边50km内未找到" + keyword);
    }

    /* 仅充电站关键词时自动写入导航状态，其他关键词由LLM自行决定是否导航 */
    if ("充电站".equals(keyword)) {
        vehicleState.setDestination(station.name);
        vehicleState.setDistance(station.distance);
        vehicleState.setLatitude(station.lat);
        vehicleState.setLongitude(station.lng);
    }

    return new ToolResult(null, "query_location",
            ToolResult.Status.SUCCESS,
            "当前位置: 经度" + lng + ", 纬度" + lat
                    + " · 最近" + keyword + ": " + station.name
                    + " · " + station.distance
                    + " · " + station.address
                    + " · 坐标: 经度" + station.lng + ", 纬度" + station.lat);
}
```

需要在文件头部新增 import：

```java
import com.google.gson.Gson;
import com.google.gson.JsonObject;
```

- [ ] **Step 3: 编译验证**

```powershell
.\gradlew.bat :app:compileReleaseJavaWithJavac --no-daemon
```

预期: BUILD SUCCESSFUL

- [ ] **Step 4: Commit**

```powershell
git add app/src/main/java/com/example/carchat/data/remote/AmapApiService.java app/src/main/java/com/example/carchat/domain/usecase/executors/QueryLocationExecutor.java
git commit -m "feat: AmapApiService 泛化为 searchNearby，QueryLocationExecutor 支持 search_keyword 参数"
```

---

### Task 4: ToolModule 更新 3 个工具的 JSON Schema

**Files:**
- Modify: `app/src/main/java/com/example/carchat/di/ToolModule.java`

- [ ] **Step 1: 更新 seat_control 工具 JSON schema**

在 `ToolModule.java` 找到 `seat_control` 注册（line 158-163），将 action enum 扩展：

```java
registry.register(new ToolDefinition(
    "seat_control",
    "控制座椅加热/制冷/位置",
    "{\"type\":\"object\",\"properties\":{\"position\":{\"type\":\"string\",\"enum\":[\"driver\",\"passenger\"]},\"action\":{\"type\":\"string\",\"enum\":[\"heating\",\"cooling\",\"move_forward\",\"move_back\",\"flatten\",\"restore\"]},\"value\":{\"type\":\"integer\",\"minimum\":0,\"maximum\":3}},\"required\":[\"position\",\"action\"]}",
    Tool.Sensitivity.LOW, Tool.Mode.SILENT,
    null, null, seatControl));
```

- [ ] **Step 2: 更新 vehicle_ac_control 工具 JSON schema**

找到 `vehicle_ac_control` 注册（line 74-79），新增 airflow 属性：

```java
registry.register(new ToolDefinition(
    "vehicle_ac_control",
    "控制车辆空调，包括开关、温度、模式、风量档位",
    "{\"type\":\"object\",\"properties\":{\"on\":{\"type\":\"boolean\"},\"temperature\":{\"type\":\"integer\",\"minimum\":16,\"maximum\":30},\"mode\":{\"type\":\"string\",\"enum\":[\"cooling\",\"heating\",\"ventilation\",\"auto\"]},\"fan_speed\":{\"type\":\"integer\",\"minimum\":1,\"maximum\":7},\"airflow\":{\"type\":\"string\",\"enum\":[\"face\",\"feet\",\"face_feet\",\"defrost\",\"avoid_people\"]}}}",
    Tool.Sensitivity.LOW, Tool.Mode.SILENT,
    null, null, vehicleAcControl));
```

- [ ] **Step 3: 更新 query_location 工具 JSON schema**

找到 `query_location` 注册（line 200-205），新增 search_keyword 参数：

```java
registry.register(new ToolDefinition(
    "query_location",
    "获取当前GPS位置并搜索附近地点",
    "{\"type\":\"object\",\"properties\":{\"search_keyword\":{\"type\":\"string\",\"description\":\"搜索关键词，例如充电站、医院、加油站，默认充电站\"}}}",
    Tool.Sensitivity.LOW, Tool.Mode.SILENT,
    null, null, queryLocation));
```

- [ ] **Step 4: 编译验证**

```powershell
.\gradlew.bat :app:compileReleaseJavaWithJavac --no-daemon
```

预期: BUILD SUCCESSFUL

- [ ] **Step 5: Commit**

```powershell
git add app/src/main/java/com/example/carchat/di/ToolModule.java
git commit -m "feat: 更新 seat_control/vehicle_ac_control/query_location 工具 JSON schema"
```

---

### Task 5: FunctionCallUseCase 系统提示词追加家人照顾规则

**Files:**
- Modify: `app/src/main/java/com/example/carchat/domain/usecase/FunctionCallUseCase.java`

- [ ] **Step 1: 在 buildSystemPrompt 中新增家人照顾规则**

在 `FunctionCallUseCase.java` 的 `buildSystemPrompt()` 方法中，在现有视频搜索规则之前（line 412 之前）插入：

```java
sb.append("【家人照顾规则】\n");
sb.append("当用户提到身体不适（如肚子疼、不舒服、难受、生病等），你必须：\n");
sb.append("1. 调用 seat_control(position=\"passenger\", action=\"heating\", value=2) 打开副驾座椅加热\n");
sb.append("2. 调用 seat_control(position=\"passenger\", action=\"flatten\") 副驾座椅躺平\n");
sb.append("3. 调用 vehicle_ac_control(airflow=\"avoid_people\") 空调切换避人模式\n");
sb.append("执行完成后用一句话告知用户已完成，然后询问：「需要我帮你导航到附近的医院吗？」\n");
sb.append("如果用户确认需要，调用 query_location(search_keyword=\"医院\") 查找医院后规划路线。\n");
sb.append("\n");
```

完整插入位置（视频搜索规则之前）：

```java
        sb.append("先调用query_location和set_drive_mode，将目的地设为充电站。\n");
        sb.append("\n");
        sb.append("【家人照顾规则】\n");
        sb.append("当用户提到身体不适（如肚子疼、不舒服、难受、生病等），你必须：\n");
        sb.append("1. 调用 seat_control(position=\"passenger\", action=\"heating\", value=2) 打开副驾座椅加热\n");
        sb.append("2. 调用 seat_control(position=\"passenger\", action=\"flatten\") 副驾座椅躺平\n");
        sb.append("3. 调用 vehicle_ac_control(airflow=\"avoid_people\") 空调切换避人模式\n");
        sb.append("执行完成后用一句话告知用户已完成，然后询问：「需要我帮你导航到附近的医院吗？」\n");
        sb.append("如果用户确认需要，调用 query_location(search_keyword=\"医院\") 查找医院后规划路线。\n");
        sb.append("\n");
        sb.append("【视频搜索规则】\n");
```

- [ ] **Step 2: 编译验证**

```powershell
.\gradlew.bat :app:compileReleaseJavaWithJavac --no-daemon
```

预期: BUILD SUCCESSFUL

- [ ] **Step 3: Commit**

```powershell
git add app/src/main/java/com/example/carchat/domain/usecase/FunctionCallUseCase.java
git commit -m "feat: 系统提示词追加家人照顾规则 — 座椅躺平+空调避人+医院导航联动"
```

---

## 最终验证

所有 Task 完成后，执行完整构建：

```powershell
.\gradlew.bat assembleRelease --no-daemon
```

预期: BUILD SUCCESSFUL
