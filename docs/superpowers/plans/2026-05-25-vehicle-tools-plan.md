# 车辆控制工具扩展实现计划

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 新增 15 个车辆控制/查询工具 + 共享状态 VehicleState，使控制后查询返回一致结果。

**Architecture:** VehicleState 单例作为状态唯一来源；15 个 Executor 注入 VehicleState，控制写、查询读；ToolModule 统一注册。TDD 流程：先写测试 → 跑红 → 实现 → 跑绿 → 提交。

**Tech Stack:** Java, JUnit 4, Mockito, Hilt (@Singleton), Gson

---

### Task 1: VehicleState 核心测试 + 实现

**Files:**
- Create: `app/src/test/java/com/example/carchat/domain/model/VehicleStateTest.java`
- Create: `app/src/main/java/com/example/carchat/domain/model/VehicleState.java`

- [ ] **Step 1: 写 VehicleState 测试**

```java
package com.example.carchat.domain.model;

import static org.junit.Assert.*;
import org.junit.Before;
import org.junit.Test;

public class VehicleStateTest {

    private VehicleState state;

    @Before
    public void setUp() {
        state = new VehicleState();
    }

    @Test
    public void defaultBatteryIs78() {
        assertEquals(78, state.getBattery());
    }

    @Test
    public void defaultRangeIs320() {
        assertEquals(320, state.getRange());
    }

    @Test
    public void defaultTirePressureIsNormal() {
        assertEquals("正常", state.getTirePressure());
    }

    @Test
    public void defaultDoorStatus() {
        assertTrue(state.getDoorLockStatus().contains("关闭已锁"));
    }

    @Test
    public void setAndGetDoorLocked() {
        state.setDoorLocked("driver", false);
        assertFalse(state.isDoorLocked("driver"));
        String status = state.getDoorLockStatus();
        assertTrue(status.contains("关闭解锁"));
    }

    @Test
    public void setAllDoorsLocked() {
        state.setDoorLocked("all", true);
        assertTrue(state.getDoorLockStatus().contains("关闭已锁"));
    }

    @Test
    public void defaultWindowStatusAllClosed() {
        String status = state.getWindowStatus();
        assertTrue(status.contains("关闭"));
    }

    @Test
    public void setAndGetWindow() {
        state.setWindow("front_left", true, 50);
        String status = state.getWindowStatus();
        assertTrue(status.contains("开启50%"));
    }

    @Test
    public void setAllWindows() {
        state.setWindow("all", true, 100);
        String status = state.getWindowStatus();
        assertTrue(status.contains("全开"));
    }

    @Test
    public void closeWindow() {
        state.setWindow("front_left", true, 50);
        state.setWindow("front_left", false, 0);
        String status = state.getWindowStatus();
        assertTrue(status.contains("关闭"));
    }

    @Test
    public void defaultSeatStatus() {
        String status = state.getSeatStatus();
        assertTrue(status.contains("位置标准"));
        assertTrue(status.contains("加热: 关闭"));
    }

    @Test
    public void setSeatHeating() {
        state.setSeatHeating("driver", 2);
        String status = state.getSeatStatus();
        assertTrue(status.contains("加热: 2档"));
    }

    @Test
    public void setSeatPosition() {
        state.setSeatPosition("passenger", "前移5");
        String status = state.getSeatStatus();
        assertTrue(status.contains("前移5"));
    }

    @Test
    public void defaultWiperStatus() {
        String status = state.getWiperStatus();
        assertTrue(status.contains("关闭"));
    }

    @Test
    public void setWiper() {
        state.setWiper("front", "high");
        String status = state.getWiperStatus();
        assertTrue(status.contains("high"));
    }

    @Test
    public void defaultLightStatus() {
        String status = state.getLightStatus();
        assertTrue(status.contains("关闭"));
    }

    @Test
    public void setLight() {
        state.setLight("low_beam", true);
        String status = state.getLightStatus();
        assertTrue(status.contains("近光灯: 开启"));
    }

    @Test
    public void setHazardLight() {
        state.setLight("hazard", true);
        String status = state.getLightStatus();
        assertTrue(status.contains("双闪: 开启"));
    }

    @Test
    public void defaultMirrorStatus() {
        String status = state.getMirrorStatus();
        assertTrue(status.contains("正常"));
        assertTrue(status.contains("加热关闭"));
    }

    @Test
    public void setMirrorFold() {
        state.setMirrorFold("left", true);
        String status = state.getMirrorStatus();
        assertTrue(status.contains("折叠"));
    }

    @Test
    public void setMirrorHeating() {
        state.setMirrorHeating("both", true);
        String status = state.getMirrorStatus();
        assertTrue(status.contains("加热开启"));
    }

    @Test
    public void setBatteryAndRange() {
        state.setBattery(50);
        state.setRange(200);
        assertEquals(50, state.getBattery());
        assertEquals(200, state.getRange());
    }

    @Test
    public void setTirePressureAbnormal() {
        state.setTirePressure("异常");
        assertEquals("异常", state.getTirePressure());
    }
}
```

- [ ] **Step 2: 运行测试，预期全部 RED（VehicleState 类不存在）**

```bash
.\gradlew.bat testReleaseUnitTest --tests "com.example.carchat.domain.model.VehicleStateTest"
```

- [ ] **Step 3: 实现 VehicleState 使测试 GREEN**

```java
package com.example.carchat.domain.model;

import javax.inject.Singleton;

@Singleton
public class VehicleState {

    private int battery = 78;
    private int range = 320;
    private String tirePressure = "正常";

    private boolean driverDoorLocked = true;
    private boolean passengerDoorLocked = true;
    private boolean rearLeftDoorLocked = true;
    private boolean rearRightDoorLocked = true;

    private boolean frontLeftWindowOpen = false;
    private int frontLeftWindowPercent = 0;
    private boolean frontRightWindowOpen = false;
    private int frontRightWindowPercent = 0;
    private boolean rearLeftWindowOpen = false;
    private int rearLeftWindowPercent = 0;
    private boolean rearRightWindowOpen = false;
    private int rearRightWindowPercent = 0;

    private String driverSeatPosition = "标准";
    private int driverSeatHeating = 0;
    private String passengerSeatPosition = "标准";
    private int passengerSeatHeating = 0;

    private String frontWiper = "关闭";
    private String rearWiper = "关闭";

    private boolean lowBeamOn = false;
    private boolean highBeamOn = false;
    private boolean fogLightOn = false;
    private boolean positionLampOn = false;
    private boolean interiorLightOn = false;
    private boolean hazardLightOn = false;

    private boolean leftMirrorFolded = false;
    private boolean rightMirrorFolded = false;
    private boolean leftMirrorHeating = false;
    private boolean rightMirrorHeating = false;

    // ===== 电量/续航/胎压 =====
    public int getBattery() { return battery; }
    public void setBattery(int battery) { this.battery = battery; }
    public int getRange() { return range; }
    public void setRange(int range) { this.range = range; }
    public String getTirePressure() { return tirePressure; }
    public void setTirePressure(String tirePressure) { this.tirePressure = tirePressure; }

    // ===== 车门 =====
    public String getDoorLockStatus() {
        return String.format("主驾车门: %s, 副驾车门: %s, 左后车门: %s, 右后车门: %s",
            doorDesc(driverDoorLocked), doorDesc(passengerDoorLocked),
            doorDesc(rearLeftDoorLocked), doorDesc(rearRightDoorLocked));
    }
    public void setDoorLocked(String position, boolean locked) {
        switch (position) {
            case "driver": driverDoorLocked = locked; break;
            case "passenger": passengerDoorLocked = locked; break;
            case "rear_left": rearLeftDoorLocked = locked; break;
            case "rear_right": rearRightDoorLocked = locked; break;
            case "all":
                driverDoorLocked = locked; passengerDoorLocked = locked;
                rearLeftDoorLocked = locked; rearRightDoorLocked = locked; break;
        }
    }
    public boolean isDoorLocked(String position) {
        switch (position) {
            case "driver": return driverDoorLocked;
            case "passenger": return passengerDoorLocked;
            case "rear_left": return rearLeftDoorLocked;
            case "rear_right": return rearRightDoorLocked;
            default: return false;
        }
    }
    private String doorDesc(boolean locked) { return locked ? "关闭已锁" : "关闭解锁"; }

    // ===== 车窗 =====
    public String getWindowStatus() {
        return String.format("主驾车窗: %s, 副驾车窗: %s, 左后车窗: %s, 右后车窗: %s",
            winDesc(frontLeftWindowOpen, frontLeftWindowPercent),
            winDesc(frontRightWindowOpen, frontRightWindowPercent),
            winDesc(rearLeftWindowOpen, rearLeftWindowPercent),
            winDesc(rearRightWindowOpen, rearRightWindowPercent));
    }
    public void setWindow(String position, boolean open, int percentage) {
        switch (position) {
            case "front_left": frontLeftWindowOpen = open; frontLeftWindowPercent = percentage; break;
            case "front_right": frontRightWindowOpen = open; frontRightWindowPercent = percentage; break;
            case "rear_left": rearLeftWindowOpen = open; rearLeftWindowPercent = percentage; break;
            case "rear_right": rearRightWindowOpen = open; rearRightWindowPercent = percentage; break;
            case "all":
                frontLeftWindowOpen = open; frontLeftWindowPercent = percentage;
                frontRightWindowOpen = open; frontRightWindowPercent = percentage;
                rearLeftWindowOpen = open; rearLeftWindowPercent = percentage;
                rearRightWindowOpen = open; rearRightWindowPercent = percentage;
                break;
        }
    }
    private String winDesc(boolean open, int pct) {
        if (!open) return "关闭";
        return pct >= 100 ? "全开" : "开启" + pct + "%";
    }

    // ===== 座椅 =====
    public String getSeatStatus() {
        return String.format("主驾座椅: %s, 加热: %s; 副驾座椅: %s, 加热: %s",
            driverSeatPosition, heatDesc(driverSeatHeating),
            passengerSeatPosition, heatDesc(passengerSeatHeating));
    }
    public void setSeatHeating(String position, int level) {
        if ("driver".equals(position)) driverSeatHeating = level;
        else passengerSeatHeating = level;
    }
    public void setSeatPosition(String position, String pos) {
        if ("driver".equals(position)) driverSeatPosition = pos;
        else passengerSeatPosition = pos;
    }
    private String heatDesc(int level) { return level == 0 ? "关闭" : level + "档"; }

    // ===== 雨刷 =====
    public String getWiperStatus() { return "前雨刷: " + frontWiper + ", 后雨刷: " + rearWiper; }
    public void setWiper(String position, String mode) {
        if ("front".equals(position)) frontWiper = mode;
        else rearWiper = mode;
    }

    // ===== 灯光 =====
    public String getLightStatus() {
        return String.format("近光灯: %s, 远光灯: %s, 雾灯: %s, 示宽灯: %s, 车内灯: %s, 双闪: %s",
            onOff(lowBeamOn), onOff(highBeamOn), onOff(fogLightOn),
            onOff(positionLampOn), onOff(interiorLightOn), onOff(hazardLightOn));
    }
    public void setLight(String light, boolean on) {
        switch (light) {
            case "low_beam": lowBeamOn = on; break;
            case "high_beam": highBeamOn = on; break;
            case "fog": fogLightOn = on; break;
            case "position_lamp": positionLampOn = on; break;
            case "interior": interiorLightOn = on; break;
            case "hazard": hazardLightOn = on; break;
        }
    }
    private String onOff(boolean on) { return on ? "开启" : "关闭"; }

    // ===== 后视镜 =====
    public String getMirrorStatus() {
        return String.format("左后视镜: %s, %s; 右后视镜: %s, %s",
            leftMirrorFolded ? "折叠" : "正常", leftMirrorHeating ? "加热开启" : "加热关闭",
            rightMirrorFolded ? "折叠" : "正常", rightMirrorHeating ? "加热开启" : "加热关闭");
    }
    public void setMirrorFold(String side, boolean folded) {
        if ("left".equals(side) || "both".equals(side)) leftMirrorFolded = folded;
        if ("right".equals(side) || "both".equals(side)) rightMirrorFolded = folded;
    }
    public void setMirrorHeating(String side, boolean on) {
        if ("left".equals(side) || "both".equals(side)) leftMirrorHeating = on;
        if ("right".equals(side) || "both".equals(side)) rightMirrorHeating = on;
    }
}
```

- [ ] **Step 4: 运行测试，预期全部 GREEN**

```bash
.\gradlew.bat testReleaseUnitTest --tests "com.example.carchat.domain.model.VehicleStateTest"
```
预期: 21 tests PASS

- [ ] **Step 5: 提交**

```bash
git add app/src/test/java/com/example/carchat/domain/model/VehicleStateTest.java app/src/main/java/com/example/carchat/domain/model/VehicleState.java
git commit -m "feat: 添加 VehicleState 共享车辆状态单例"
```

---

### Task 2: 9 个查询 Executor TDD

**Files:**
- Create: `app/src/test/java/com/example/carchat/domain/usecase/executors/QueryExecutorsTest.java`
- Create: 9 executor files under `app/src/main/java/com/example/carchat/domain/usecase/executors/`

- [ ] **Step 1: 写查询 Executor 测试**

```java
package com.example.carchat.domain.usecase.executors;

import static org.junit.Assert.*;
import com.example.carchat.domain.model.ToolResult;
import com.example.carchat.domain.model.VehicleState;
import org.junit.Before;
import org.junit.Test;

public class QueryExecutorsTest {

    private VehicleState state;

    @Before
    public void setUp() {
        state = new VehicleState();
    }

    @Test
    public void queryBatteryStatus() throws Exception {
        QueryBatteryStatusExecutor e = new QueryBatteryStatusExecutor(state);
        ToolResult r = e.execute("{}");
        assertEquals(ToolResult.Status.SUCCESS, r.getStatus());
        assertTrue(r.getContent().contains("78%"));
    }

    @Test
    public void queryRangeStatus() throws Exception {
        QueryRangeStatusExecutor e = new QueryRangeStatusExecutor(state);
        ToolResult r = e.execute("{}");
        assertTrue(r.getContent().contains("320km"));
    }

    @Test
    public void queryTireStatus() throws Exception {
        QueryTireStatusExecutor e = new QueryTireStatusExecutor(state);
        ToolResult r = e.execute("{}");
        assertTrue(r.getContent().contains("正常"));
    }

    @Test
    public void queryDoorStatus() throws Exception {
        QueryDoorStatusExecutor e = new QueryDoorStatusExecutor(state);
        ToolResult r = e.execute("{}");
        assertTrue(r.getContent().contains("主驾车门"));
    }

    @Test
    public void queryWindowStatus() throws Exception {
        QueryWindowStatusExecutor e = new QueryWindowStatusExecutor(state);
        ToolResult r = e.execute("{}");
        assertTrue(r.getContent().contains("主驾车窗"));
    }

    @Test
    public void querySeatStatus() throws Exception {
        QuerySeatStatusExecutor e = new QuerySeatStatusExecutor(state);
        ToolResult r = e.execute("{}");
        assertTrue(r.getContent().contains("位置标准"));
    }

    @Test
    public void queryWiperStatus() throws Exception {
        QueryWiperStatusExecutor e = new QueryWiperStatusExecutor(state);
        ToolResult r = e.execute("{}");
        assertTrue(r.getContent().contains("前雨刷"));
    }

    @Test
    public void queryLightStatus() throws Exception {
        QueryLightStatusExecutor e = new QueryLightStatusExecutor(state);
        ToolResult r = e.execute("{}");
        assertTrue(r.getContent().contains("近光灯"));
    }

    @Test
    public void queryMirrorStatus() throws Exception {
        QueryMirrorStatusExecutor e = new QueryMirrorStatusExecutor(state);
        ToolResult r = e.execute("{}");
        assertTrue(r.getContent().contains("后视镜"));
    }
}
```

- [ ] **Step 2: 运行测试，预期 RED（类不存在）**

```bash
.\gradlew.bat testReleaseUnitTest --tests "com.example.carchat.domain.usecase.executors.QueryExecutorsTest"
```

- [ ] **Step 3: 实现 9 个查询 Executor**

全部遵循同一模式，注入 VehicleState，execute() 调用对应 get 方法：

**QueryBatteryStatusExecutor.java**
```java
package com.example.carchat.domain.usecase.executors;

import com.example.carchat.domain.model.ToolResult;
import com.example.carchat.domain.model.VehicleState;
import com.example.carchat.domain.usecase.ToolExecutor;
import javax.inject.Inject;

public class QueryBatteryStatusExecutor implements ToolExecutor {
    private final VehicleState state;
    @Inject
    public QueryBatteryStatusExecutor(VehicleState state) { this.state = state; }
    @Override
    public ToolResult execute(String argumentsJson) throws Exception {
        return new ToolResult(null, "query_battery_status",
            ToolResult.Status.SUCCESS, "电量" + state.getBattery() + "%");
    }
}
```

**QueryRangeStatusExecutor.java** — 同样模式，`state.getRange() + "km"`
**QueryTireStatusExecutor.java** — `state.getTirePressure()`
**QueryDoorStatusExecutor.java** — `state.getDoorLockStatus()`
**QueryWindowStatusExecutor.java** — `state.getWindowStatus()`
**QuerySeatStatusExecutor.java** — `state.getSeatStatus()`
**QueryWiperStatusExecutor.java** — `state.getWiperStatus()`
**QueryLightStatusExecutor.java** — `state.getLightStatus()`
**QueryMirrorStatusExecutor.java** — `state.getMirrorStatus()`

- [ ] **Step 4: 运行测试，预期 GREEN**

```bash
.\gradlew.bat testReleaseUnitTest --tests "com.example.carchat.domain.usecase.executors.QueryExecutorsTest"
```
预期: 9 tests PASS

- [ ] **Step 5: 提交**

```bash
git add app/src/test/java/com/example/carchat/domain/usecase/executors/QueryExecutorsTest.java app/src/main/java/com/example/carchat/domain/usecase/executors/QueryBatteryStatusExecutor.java ...(9 files)
git commit -m "feat: 添加 9 个车辆状态查询工具"
```

---

### Task 3: 6 个控制 Executor TDD

**Files:**
- Create: `app/src/test/java/com/example/carchat/domain/usecase/executors/ControlExecutorsTest.java`
- Create: 6 executor files under same package

- [ ] **Step 1: 写控制 Executor 测试**

```java
package com.example.carchat.domain.usecase.executors;

import static org.junit.Assert.*;
import com.example.carchat.domain.model.ToolResult;
import com.example.carchat.domain.model.VehicleState;
import org.junit.Before;
import org.junit.Test;

public class ControlExecutorsTest {

    private VehicleState state;

    @Before
    public void setUp() {
        state = new VehicleState();
    }

    @Test
    public void doorControlUnlockDriver() throws Exception {
        DoorControlExecutor e = new DoorControlExecutor(state);
        ToolResult r = e.execute("{\"position\":\"driver\",\"action\":\"unlock\"}");
        assertEquals(ToolResult.Status.SUCCESS, r.getStatus());
        assertFalse(state.isDoorLocked("driver"));
    }

    @Test
    public void doorControlLockAll() throws Exception {
        DoorControlExecutor e = new DoorControlExecutor(state);
        state.setDoorLocked("all", false);
        e.execute("{\"position\":\"all\",\"action\":\"lock\"}");
        assertTrue(state.isDoorLocked("driver"));
        assertTrue(state.isDoorLocked("passenger"));
    }

    @Test
    public void windowControlOpen() throws Exception {
        WindowControlExecutor e = new WindowControlExecutor(state);
        e.execute("{\"position\":\"front_left\",\"action\":\"open\",\"percentage\":50}");
        assertTrue(state.getWindowStatus().contains("开启50%"));
    }

    @Test
    public void windowControlClose() throws Exception {
        WindowControlExecutor e = new WindowControlExecutor(state);
        e.execute("{\"position\":\"all\",\"action\":\"close\",\"percentage\":0}");
        assertFalse(state.getWindowStatus().contains("开启"));
    }

    @Test
    public void seatControlHeating() throws Exception {
        SeatControlExecutor e = new SeatControlExecutor(state);
        e.execute("{\"position\":\"driver\",\"action\":\"heating\",\"value\":3}");
        assertTrue(state.getSeatStatus().contains("加热: 3档"));
    }

    @Test
    public void seatControlCooling() throws Exception {
        SeatControlExecutor e = new SeatControlExecutor(state);
        state.setSeatHeating("driver", 3);
        e.execute("{\"position\":\"driver\",\"action\":\"cooling\"}");
        assertTrue(state.getSeatStatus().contains("加热: 关闭"));
    }

    @Test
    public void wiperControlFront() throws Exception {
        WiperControlExecutor e = new WiperControlExecutor(state);
        e.execute("{\"position\":\"front\",\"action\":\"high\"}");
        assertTrue(state.getWiperStatus().contains("前雨刷: high"));
    }

    @Test
    public void lightControlOn() throws Exception {
        LightControlExecutor e = new LightControlExecutor(state);
        e.execute("{\"light\":\"low_beam\",\"action\":\"on\"}");
        assertTrue(state.getLightStatus().contains("近光灯: 开启"));
    }

    @Test
    public void lightControlOff() throws Exception {
        LightControlExecutor e = new LightControlExecutor(state);
        e.execute("{\"light\":\"hazard\",\"action\":\"on\"}");
        e.execute("{\"light\":\"hazard\",\"action\":\"off\"}");
        assertTrue(state.getLightStatus().contains("双闪: 关闭"));
    }

    @Test
    public void mirrorControlFoldAndHeat() throws Exception {
        MirrorControlExecutor e = new MirrorControlExecutor(state);
        e.execute("{\"side\":\"both\",\"action\":\"fold\"}");
        e.execute("{\"side\":\"right\",\"action\":\"heat_on\"}");
        String s = state.getMirrorStatus();
        assertTrue(s.contains("折叠"));
        assertTrue(s.contains("加热开启"));
    }
}
```

- [ ] **Step 2: 运行测试，预期 RED**

```bash
.\gradlew.bat testReleaseUnitTest --tests "com.example.carchat.domain.usecase.executors.ControlExecutorsTest"
```

- [ ] **Step 3: 实现 6 个控制 Executor**

**DoorControlExecutor.java**
```java
package com.example.carchat.domain.usecase.executors;
import com.example.carchat.domain.model.ToolResult;
import com.example.carchat.domain.model.VehicleState;
import com.example.carchat.domain.usecase.ToolExecutor;
import com.google.gson.Gson;
import com.google.gson.JsonObject;
import javax.inject.Inject;

public class DoorControlExecutor implements ToolExecutor {
    private final VehicleState state;
    private final Gson gson = new Gson();
    @Inject
    public DoorControlExecutor(VehicleState state) { this.state = state; }
    @Override
    public ToolResult execute(String argumentsJson) throws Exception {
        JsonObject args = gson.fromJson(argumentsJson, JsonObject.class);
        String position = args.get("position").getAsString();
        boolean lock = "lock".equals(args.get("action").getAsString());
        state.setDoorLocked(position, lock);
        return new ToolResult(null, "door_control", ToolResult.Status.SUCCESS,
            (lock ? "已上锁 " : "已解锁 ") + position + "车门");
    }
}
```

**WindowControlExecutor.java** — 解析 position/action/percentage，调用 `state.setWindow()`
**SeatControlExecutor.java** — 解析 position/action/value，调用 `state.setSeatHeating()` / `state.setSeatPosition()`
**WiperControlExecutor.java** — 解析 position/action，调用 `state.setWiper()`
**LightControlExecutor.java** — 解析 light/action，调用 `state.setLight()`
**MirrorControlExecutor.java** — 解析 side/action，调用 `state.setMirrorFold()` / `state.setMirrorHeating()`

- [ ] **Step 4: 运行测试，预期 GREEN**

```bash
.\gradlew.bat testReleaseUnitTest --tests "com.example.carchat.domain.usecase.executors.ControlExecutorsTest"
```
预期: 10 tests PASS

- [ ] **Step 5: 提交**

```bash
git add ...(6 executor + test)
git commit -m "feat: 添加 6 个车辆控制工具"
```

---

### Task 4: ToolModule 注册 + 清理

**Files:**
- Modify: `app/src/main/java/com/example/carchat/di/ToolModule.java`
- Delete: `app/src/main/java/com/example/carchat/domain/usecase/executors/QueryVehicleStatusExecutor.java`

- [ ] **Step 1: 更新 ToolModule，注册 15 个新工具，移除 query_vehicle_status**

修改 `provideToolRegistry()` 方法参数和注册代码：

```java
    @Provides
    @Singleton
    ToolRegistry provideToolRegistry(
            QueryAcStatusExecutor queryAcStatus,
            QueryBatteryStatusExecutor queryBattery,
            QueryRangeStatusExecutor queryRange,
            QueryTireStatusExecutor queryTire,
            QueryDoorStatusExecutor queryDoor,
            QueryWindowStatusExecutor queryWindow,
            QuerySeatStatusExecutor querySeat,
            QueryWiperStatusExecutor queryWiper,
            QueryLightStatusExecutor queryLight,
            QueryMirrorStatusExecutor queryMirror,
            VehicleAcControlExecutor vehicleAcControl,
            DoorControlExecutor doorControl,
            WindowControlExecutor windowControl,
            SeatControlExecutor seatControl,
            WiperControlExecutor wiperControl,
            LightControlExecutor lightControl,
            MirrorControlExecutor mirrorControl
    ) {
        ToolRegistry registry = new ToolRegistry();

        // 原有工具
        registry.register(new ToolDefinition(
            "query_ac_status",
            "查询车辆空调当前状态，包括开关、温度、模式、风量",
            "{\"type\":\"object\",\"properties\":{}}",
            Tool.Sensitivity.LOW, Tool.Mode.SILENT,
            "空调: {on}, 温度{temperature}°C, 模式{mode}, 风量{fan_speed}",
            null, queryAcStatus));

        registry.register(new ToolDefinition(
            "vehicle_ac_control",
            "控制车辆空调，包括开关、温度、模式、风量档位",
            "{\"type\":\"object\",\"properties\":{\"on\":{\"type\":\"boolean\"},\"temperature\":{\"type\":\"integer\",\"minimum\":16,\"maximum\":30},\"mode\":{\"type\":\"string\",\"enum\":[\"cooling\",\"heating\",\"ventilation\",\"auto\"]},\"fan_speed\":{\"type\":\"integer\",\"minimum\":1,\"maximum\":7}}}",
            Tool.Sensitivity.HIGH, Tool.Mode.VISIBLE,
            null, null, vehicleAcControl));

        // 新增查询工具（LOW/SILENT，无参数）
        registry.register(new ToolDefinition("query_battery_status", "查询电池电量百分比", "{\"type\":\"object\",\"properties\":{}}", Tool.Sensitivity.LOW, Tool.Mode.SILENT, null, null, queryBattery));
        registry.register(new ToolDefinition("query_range_status", "查询剩余续航里程", "{\"type\":\"object\",\"properties\":{}}", Tool.Sensitivity.LOW, Tool.Mode.SILENT, null, null, queryRange));
        registry.register(new ToolDefinition("query_tire_status", "查询胎压是否正常", "{\"type\":\"object\",\"properties\":{}}", Tool.Sensitivity.LOW, Tool.Mode.SILENT, null, null, queryTire));
        registry.register(new ToolDefinition("query_door_status", "查询车门锁定状态", "{\"type\":\"object\",\"properties\":{}}", Tool.Sensitivity.LOW, Tool.Mode.SILENT, null, null, queryDoor));
        registry.register(new ToolDefinition("query_window_status", "查询车窗开关状态", "{\"type\":\"object\",\"properties\":{}}", Tool.Sensitivity.LOW, Tool.Mode.SILENT, null, null, queryWindow));
        registry.register(new ToolDefinition("query_seat_status", "查询座椅位置和加热状态", "{\"type\":\"object\",\"properties\":{}}", Tool.Sensitivity.LOW, Tool.Mode.SILENT, null, null, querySeat));
        registry.register(new ToolDefinition("query_wiper_status", "查询雨刷工作状态", "{\"type\":\"object\",\"properties\":{}}", Tool.Sensitivity.LOW, Tool.Mode.SILENT, null, null, queryWiper));
        registry.register(new ToolDefinition("query_light_status", "查询灯光开关状态", "{\"type\":\"object\",\"properties\":{}}", Tool.Sensitivity.LOW, Tool.Mode.SILENT, null, null, queryLight));
        registry.register(new ToolDefinition("query_mirror_status", "查询后视镜折叠和加热状态", "{\"type\":\"object\",\"properties\":{}}", Tool.Sensitivity.LOW, Tool.Mode.SILENT, null, null, queryMirror));

        // 新增控制工具（HIGH/VISIBLE，有参数）
        registry.register(new ToolDefinition("door_control", "控制车门上锁/解锁", "{\"type\":\"object\",\"properties\":{\"position\":{\"type\":\"string\",\"enum\":[\"driver\",\"passenger\",\"rear_left\",\"rear_right\",\"all\"]},\"action\":{\"type\":\"string\",\"enum\":[\"lock\",\"unlock\"]}},\"required\":[\"position\",\"action\"]}", Tool.Sensitivity.HIGH, Tool.Mode.VISIBLE, null, null, doorControl));
        registry.register(new ToolDefinition("window_control", "控制车窗开关及开度", "{\"type\":\"object\",\"properties\":{\"position\":{\"type\":\"string\",\"enum\":[\"front_left\",\"front_right\",\"rear_left\",\"rear_right\",\"all\"]},\"action\":{\"type\":\"string\",\"enum\":[\"open\",\"close\"]},\"percentage\":{\"type\":\"integer\",\"minimum\":0,\"maximum\":100}},\"required\":[\"position\",\"action\"]}", Tool.Sensitivity.HIGH, Tool.Mode.VISIBLE, null, null, windowControl));
        registry.register(new ToolDefinition("seat_control", "控制座椅加热/制冷/位置", "{\"type\":\"object\",\"properties\":{\"position\":{\"type\":\"string\",\"enum\":[\"driver\",\"passenger\"]},\"action\":{\"type\":\"string\",\"enum\":[\"heating\",\"cooling\",\"move_forward\",\"move_back\"]},\"value\":{\"type\":\"integer\",\"minimum\":0,\"maximum\":3}},\"required\":[\"position\",\"action\"]}", Tool.Sensitivity.HIGH, Tool.Mode.VISIBLE, null, null, seatControl));
        registry.register(new ToolDefinition("wiper_control", "控制雨刷工作模式", "{\"type\":\"object\",\"properties\":{\"position\":{\"type\":\"string\",\"enum\":[\"front\",\"rear\"]},\"action\":{\"type\":\"string\",\"enum\":[\"off\",\"low\",\"high\",\"auto\"]}},\"required\":[\"position\",\"action\"]}", Tool.Sensitivity.HIGH, Tool.Mode.VISIBLE, null, null, wiperControl));
        registry.register(new ToolDefinition("light_control", "控制灯光开关", "{\"type\":\"object\",\"properties\":{\"light\":{\"type\":\"string\",\"enum\":[\"low_beam\",\"high_beam\",\"fog\",\"position_lamp\",\"interior\",\"hazard\"]},\"action\":{\"type\":\"string\",\"enum\":[\"on\",\"off\"]}},\"required\":[\"light\",\"action\"]}", Tool.Sensitivity.HIGH, Tool.Mode.VISIBLE, null, null, lightControl));
        registry.register(new ToolDefinition("mirror_control", "控制后视镜折叠和加热", "{\"type\":\"object\",\"properties\":{\"side\":{\"type\":\"string\",\"enum\":[\"left\",\"right\",\"both\"]},\"action\":{\"type\":\"string\",\"enum\":[\"fold\",\"unfold\",\"heat_on\",\"heat_off\"]}},\"required\":[\"side\",\"action\"]}", Tool.Sensitivity.HIGH, Tool.Mode.VISIBLE, null, null, mirrorControl));

        return registry;
    }
```

- [ ] **Step 2: 删除 QueryVehicleStatusExecutor.java**

```bash
Remove-Item "app\src\main\java\com\example\carchat\domain\usecase\executors\QueryVehicleStatusExecutor.java"
```

- [ ] **Step 3: 编译 + 全量测试验证**

```bash
.\gradlew.bat assembleRelease
.\gradlew.bat testReleaseUnitTest
```

- [ ] **Step 4: 提交**

```bash
git add app/src/main/java/com/example/carchat/di/ToolModule.java
git rm app/src/main/java/com/example/carchat/domain/usecase/executors/QueryVehicleStatusExecutor.java
git commit -m "feat: ToolModule 注册 15 个新车辆工具，移除旧的 query_vehicle_status"
```

---

### Task 5: 最终验证

- [ ] **Step 1: clean build + 全量测试**

```bash
.\gradlew.bat clean assembleRelease
.\gradlew.bat testReleaseUnitTest
```
预期: BUILD SUCCESSFUL + 40 tests PASS (21 VehicleState + 9 query + 10 control)
