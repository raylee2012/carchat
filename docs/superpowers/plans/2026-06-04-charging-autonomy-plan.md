# 充电自主规划 — 实现计划

> **Goal:** 电量<25%时自动GPS定位→高德查充电站→切ECO→LLM生成导航卡片

**Architecture:** 新增 LocationProvider (GPS)、AmapApiService (高德POI)、两个工具 Executor (query_location/set_drive_mode)、VehicleState.ecoMode 字段。充电站导航复用现有 navi_confirm 卡片机制（LLM 调 navigation 工具）。

**Tech Stack:** Java, OkHttp, Hilt, 高德 REST API

---

### Task 1: VehicleState — ecoMode 字段

**Files:** `app/src/main/java/com/example/carchat/domain/model/VehicleState.java`

```java
// 在 battery/range 字段区域添加
private boolean ecoMode = false;

public boolean isEcoMode() { return ecoMode; }

public void setEcoMode(boolean ecoMode) {
    if (this.ecoMode != ecoMode) {
        this.ecoMode = ecoMode;
        markChanged();
        notifyStateChanged();
    }
}
```

---

### Task 2: LocationProvider — GPS 定位

**Files:** Create `app/src/main/java/com/example/carchat/data/local/LocationProvider.java`

```java
@Singleton
public class LocationProvider {
    private final Context context;

    @Inject
    public LocationProvider(@ApplicationContext Context context) {
        this.context = context;
    }

    @Nullable
    public double[] getLastLocation() {
        LocationManager lm = (LocationManager) context.getSystemService(Context.LOCATION_SERVICE);
        if (lm == null) return null;
        if (ContextCompat.checkSelfPermission(context, Manifest.permission.ACCESS_FINE_LOCATION)
                != PackageManager.PERMISSION_GRANTED) return null;
        Location loc = lm.getLastKnownLocation(LocationManager.GPS_PROVIDER);
        if (loc == null) loc = lm.getLastKnownLocation(LocationManager.NETWORK_PROVIDER);
        if (loc == null) return null;
        return new double[]{ loc.getLongitude(), loc.getLatitude() };
    }
}
```

---

### Task 3: AmapApiService — 高德 POI 搜索

**Files:** Create `app/src/main/java/com/example/carchat/data/remote/AmapApiService.java`

```java
@Singleton
public class AmapApiService {
    private static final String BASE_URL = "https://restapi.amap.com/v3/place/around";
    private final OkHttpClient client = new OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS).readTimeout(10, TimeUnit.SECONDS).build();
    private final Gson gson = new Gson();

    @Inject public AmapApiService() {}

    @Nullable
    public ChargingStationResult searchNearestStation(double lng, double lat, String apiKey) {
        String url = BASE_URL + "?key=" + apiKey
            + "&location=" + lng + "," + lat
            + "&types=011900&radius=50000&coordsys=gps&sortrule=distance";
        // OkHttp GET → parse JSON → return first station or null
    }

    public static class ChargingStationResult {
        public final String name, address, distance;
        public final double lng, lat;
        // constructor
    }
}
```

---

### Task 4: Executor — query_location

**Files:** Create `app/src/main/java/com/example/carchat/domain/usecase/executors/QueryLocationExecutor.java`

```java
public class QueryLocationExecutor implements ToolExecutor {
    private final LocationProvider locationProvider;
    private final AmapApiService amapApiService;

    @Override
    public ToolResult execute(String arguments) {
        double[] coords = locationProvider.getLastLocation();
        if (coords == null) return new ToolResult("location", ...).error("GPS定位失败");
        String apiKey = ApiKeyManager.getAmapKey(???); // 需要 Context，通过构造注入
        ChargingStationResult station = amapApiService.searchNearestStation(coords[0], coords[1], apiKey);
        // 组装返回结果
    }
}
```

**注意**: ToolExecutor 的 execute(args) 没有 Context。需要用 Application Context 注入。

---

### Task 5: Executor — set_drive_mode

**Files:** Create `app/src/main/java/com/example/carchat/domain/usecase/executors/SetDriveModeExecutor.java`

```java
public class SetDriveModeExecutor implements ToolExecutor {
    private final VehicleState vehicleState;

    @Override
    public ToolResult execute(String arguments) {
        // 解析 mode 参数 (eco/normal/sport)
        vehicleState.setEcoMode("eco".equals(mode));
        return new ToolResult("set_drive_mode", ...).success("已切换为" + mode + "模式");
    }
}
```

---

### Task 6: ToolModule — 注册新工具

**Files:** `app/src/main/java/com/example/carchat/di/ToolModule.java`

```java
// query_location: 无参数, LOW/SILENT
@Provides @IntoSet
ToolDefinition provideQueryLocationTool(LocationProvider lp, AmapApiService amap, @ApplicationContext Context ctx) {
    return new ToolDefinition("query_location", "获取当前位置GPS坐标及最近充电站",
        "{\"type\":\"object\",\"properties\":{}}",
        Tool.Sensitivity.LOW, Tool.Mode.SILENT,
        null, null,
        new QueryLocationExecutor(lp, amap, ctx));
}

// set_drive_mode: 有 mode 参数
@Provides @IntoSet
ToolDefinition provideSetDriveModeTool(VehicleState vs) {
    return new ToolDefinition("set_drive_mode", "切换驾驶模式",
        "{\"type\":\"object\",\"properties\":{\"mode\":{\"type\":\"string\",\"enum\":[\"eco\",\"normal\",\"sport\"]}},\"required\":[\"mode\"]}",
        Tool.Sensitivity.LOW, Tool.Mode.SILENT,
        null, null,
        new SetDriveModeExecutor(vs));
}
```

---

### Task 7: ApiKeyManager + 设置页 — 高德 Key

**Files:** `ApiKeyManager.java`, `SettingsActivity.java`, `activity_settings.xml`, `strings.xml`

- ApiKeyManager 新增 `KEY_AMAP_API_KEY`、`getAmapKey()`、`saveAmapKey()`
- 设置页新增输入框区域

---

### Task 8: 系统提示词替换

**Files:** `FunctionCallUseCase.java — buildSystemPrompt()`

删除旧的 `<10% 提醒规则`，替换为新的 `<25% 充电规划规则`。

---

### Task 9: 权限

**Files:** `AndroidManifest.xml`

```xml
<uses-permission android:name="android.permission.ACCESS_FINE_LOCATION" />
```

LocationProvider 中已含运行时权限检查，不新增 Activity 代码。

---

### Task 10: 编译 + 所有测试
