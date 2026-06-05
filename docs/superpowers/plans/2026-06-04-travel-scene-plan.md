# 旅行场景 — 实施计划

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** LLM 自然语言理解旅行/露营场景，联动大床房模式+吸顶屏+蓝色呼吸氛围灯+白噪音

**Architecture:** 方案 A — 3 个新 Executor + 扩展 seat_control，3 新文件 + 4 改文件

**Tech Stack:** Java, VehicleState Singleton, ToolExecutor 接口, Gson

---

### Task 1: VehicleState 新增 6 个字段

**Files:**
- Modify: `app/src/main/java/com/example/carchat/domain/model/VehicleState.java`

- [ ] **Step 1: 新增吸顶屏 + 氛围灯 + 音效 + 后排座椅字段**

在 `VehicleState.java` 氛围灯区域（line 111 附近，hazardLightOn 之后）新增：

```java
// 吸顶屏
private boolean ceilingScreenOn = false;

// 氛围灯: off / red / blue / green / purple / yellow / white
private String ambientColor = "off";
// 氛围灯模式: static / breathing / gradient
private String ambientMode = "static";

// 音效: off / white_noise / rain / ocean / stream / birdsong
private String soundEffect = "off";
```

在座位区域（line 99 附近，passengerSeatHeating 之后）新增：

```java
// 后排座椅状态: 标准 / 收起
private String rearLeftSeatState = "标准";
private String rearRightSeatState = "标准";
```

- [ ] **Step 2: 新增 getter/setter**

在对应区域加 getter/setter（遵循现有单行模式）：

```java
public boolean isCeilingScreenOn() { return ceilingScreenOn; }
public void setCeilingScreenOn(boolean on) { markChanged("ceilingScreenOn"); this.ceilingScreenOn = on; notifyStateChanged(); }

public String getAmbientColor() { return ambientColor; }
public void setAmbientColor(String c) { markChanged("ambientColor"); this.ambientColor = c; notifyStateChanged(); }
public String getAmbientMode() { return ambientMode; }
public void setAmbientMode(String m) { markChanged("ambientMode"); this.ambientMode = m; notifyStateChanged(); }

public String getSoundEffect() { return soundEffect; }
public void setSoundEffect(String e) { markChanged("soundEffect"); this.soundEffect = e; notifyStateChanged(); }

public String getRearLeftSeatState() { return rearLeftSeatState; }
public void setRearLeftSeatState(String s) { markChanged("rearLeftSeat"); this.rearLeftSeatState = s; notifyStateChanged(); }
public String getRearRightSeatState() { return rearRightSeatState; }
public void setRearRightSeatState(String s) { markChanged("rearRightSeat"); this.rearRightSeatState = s; notifyStateChanged(); }
```

- [ ] **Step 3: 更新 setSeatPosition 方法**

修改现有的 `setSeatPosition` 方法以支持后排位置：

```java
public void setSeatPosition(String position, String pos) {
    if ("driver".equals(position)) { markChanged("seatPosition_driver"); driverSeatPosition = pos; }
    else if ("passenger".equals(position)) { markChanged("seatPosition_passenger"); passengerSeatPosition = pos; }
    else if ("rear_left".equals(position)) { markChanged("rearLeftSeat"); rearLeftSeatState = pos; }
    else if ("rear_right".equals(position)) { markChanged("rearRightSeat"); rearRightSeatState = pos; }
    else if ("rear_all".equals(position)) {
        markChanged("rearLeftSeat"); rearLeftSeatState = pos;
        markChanged("rearRightSeat"); rearRightSeatState = pos;
    }
    notifyStateChanged();
}
```

- [ ] **Step 4: 更新 getSeatStatus 和 getSeatText**

`getSeatStatus()` 末尾追加后排：

```java
public String getSeatStatus() {
    return String.format("主驾座椅: 位置%s, 加热: %s; 副驾座椅: 位置%s, 加热: %s; 左后: %s, 右后: %s",
        driverSeatPosition, heatDesc(driverSeatHeating),
        passengerSeatPosition, heatDesc(passengerSeatHeating),
        rearLeftSeatState, rearRightSeatState);
}
```

- [ ] **Step 5: 编译验证**

```powershell
.\gradlew.bat :app:compileReleaseJavaWithJavac --no-daemon
```

预期: BUILD SUCCESSFUL

---

### Task 2: CeilingScreenControlExecutor

**Files:**
- Create: `app/src/main/java/com/example/carchat/domain/usecase/executors/CeilingScreenControlExecutor.java`

- [ ] **Step 1: 新建文件**

```java
package com.example.carchat.domain.usecase.executors;

import com.example.carchat.domain.model.ToolResult;
import com.example.carchat.domain.model.VehicleState;
import com.example.carchat.domain.usecase.ToolExecutor;
import com.google.gson.Gson;
import com.google.gson.JsonObject;

import javax.inject.Inject;

public class CeilingScreenControlExecutor implements ToolExecutor {
    private final VehicleState state;
    private final Gson gson = new Gson();

    @Inject
    public CeilingScreenControlExecutor(VehicleState state) { this.state = state; }

    @Override
    public ToolResult execute(String argumentsJson) throws Exception {
        JsonObject args = gson.fromJson(argumentsJson, JsonObject.class);
        boolean on = "on".equals(args.get("action").getAsString());
        state.setCeilingScreenOn(on);
        return new ToolResult(null, "ceiling_screen_control", ToolResult.Status.SUCCESS,
            "吸顶屏已" + (on ? "打开" : "关闭"));
    }
}
```

- [ ] **Step 2: 编译验证**

```powershell
.\gradlew.bat :app:compileReleaseJavaWithJavac --no-daemon
```

---

### Task 3: AmbientLightControlExecutor

**Files:**
- Create: `app/src/main/java/com/example/carchat/domain/usecase/executors/AmbientLightControlExecutor.java`

- [ ] **Step 1: 新建文件**

```java
package com.example.carchat.domain.usecase.executors;

import com.example.carchat.domain.model.ToolResult;
import com.example.carchat.domain.model.VehicleState;
import com.example.carchat.domain.usecase.ToolExecutor;
import com.google.gson.Gson;
import com.google.gson.JsonObject;

import javax.inject.Inject;

public class AmbientLightControlExecutor implements ToolExecutor {
    private final VehicleState state;
    private final Gson gson = new Gson();

    @Inject
    public AmbientLightControlExecutor(VehicleState state) { this.state = state; }

    @Override
    public ToolResult execute(String argumentsJson) throws Exception {
        JsonObject args = gson.fromJson(argumentsJson, JsonObject.class);

        String color = null;
        if (args.has("color")) {
            color = args.get("color").getAsString();
            state.setAmbientColor(color);
        }

        String mode = null;
        if (args.has("mode")) {
            mode = args.get("mode").getAsString();
            state.setAmbientMode(mode);
        }

        String curColor = state.getAmbientColor();
        String curMode = state.getAmbientMode();
        String desc = "off".equals(curColor)
            ? "氛围灯已关闭"
            : "氛围灯: " + curColor + " " + curMode;

        return new ToolResult(null, "ambient_light_control", ToolResult.Status.SUCCESS, desc);
    }
}
```

- [ ] **Step 2: 编译验证**

```powershell
.\gradlew.bat :app:compileReleaseJavaWithJavac --no-daemon
```

---

### Task 4: SoundEffectExecutor

**Files:**
- Create: `app/src/main/java/com/example/carchat/domain/usecase/executors/SoundEffectExecutor.java`

- [ ] **Step 1: 新建文件**

```java
package com.example.carchat.domain.usecase.executors;

import com.example.carchat.domain.model.ToolResult;
import com.example.carchat.domain.model.VehicleState;
import com.example.carchat.domain.usecase.ToolExecutor;
import com.google.gson.Gson;
import com.google.gson.JsonObject;

import javax.inject.Inject;

public class SoundEffectExecutor implements ToolExecutor {
    private final VehicleState state;
    private final Gson gson = new Gson();

    @Inject
    public SoundEffectExecutor(VehicleState state) { this.state = state; }

    @Override
    public ToolResult execute(String argumentsJson) throws Exception {
        JsonObject args = gson.fromJson(argumentsJson, JsonObject.class);
        String effect = args.get("effect").getAsString();
        state.setSoundEffect(effect);

        String desc;
        switch (effect) {
            case "white_noise": desc = "白噪音"; break;
            case "rain": desc = "雨声"; break;
            case "ocean": desc = "海浪"; break;
            case "stream": desc = "溪流"; break;
            case "birdsong": desc = "鸟鸣"; break;
            default: desc = "已关闭";
        }
        return new ToolResult(null, "sound_effect_control", ToolResult.Status.SUCCESS,
            "音效: " + desc);
    }
}
```

- [ ] **Step 2: 编译验证**

```powershell
.\gradlew.bat :app:compileReleaseJavaWithJavac --no-daemon
```

---

### Task 5: SeatControlExecutor 扩展后排 fold/unfold

**Files:**
- Modify: `app/src/main/java/com/example/carchat/domain/usecase/executors/SeatControlExecutor.java`

- [ ] **Step 1: 新增 fold/unfold 分支**

在 `SeatControlExecutor.java` 添加 fold/unfold action 处理。修改 execute() 方法：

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
    } else if ("fold".equals(action)) {
        state.setSeatPosition(position, "收起");
    } else if ("unfold".equals(action)) {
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

---

### Task 6: ToolModule 注册 3 个新工具 + 更新 seat_control

**Files:**
- Modify: `app/src/main/java/com/example/carchat/di/ToolModule.java`

- [ ] **Step 1: 新增 import**

在文件顶部 import 区域追加：

```java
import com.example.carchat.domain.usecase.executors.CeilingScreenControlExecutor;
import com.example.carchat.domain.usecase.executors.AmbientLightControlExecutor;
import com.example.carchat.domain.usecase.executors.SoundEffectExecutor;
```

- [ ] **Step 2: provideToolRegistry 参数追加**

在 `provideToolRegistry(` 方法签名末尾追加 3 个参数：

```java
    SoundEffectExecutor soundEffect,
    CeilingScreenControlExecutor ceilingScreen,
    AmbientLightControlExecutor ambientLight
```

- [ ] **Step 3: 注册 3 个新工具**

在 `provideToolRegistry` 方法中，任何位置插入 3 个注册：

```java
registry.register(new ToolDefinition(
    "ceiling_screen_control",
    "控制吸顶屏开关",
    "{\"type\":\"object\",\"properties\":{\"action\":{\"type\":\"string\",\"enum\":[\"on\",\"off\"]}},\"required\":[\"action\"]}",
    Tool.Sensitivity.LOW, Tool.Mode.SILENT,
    null, null, ceilingScreen));

registry.register(new ToolDefinition(
    "ambient_light_control",
    "控制氛围灯颜色和模式",
    "{\"type\":\"object\",\"properties\":{\"color\":{\"type\":\"string\",\"enum\":[\"off\",\"red\",\"blue\",\"green\",\"purple\",\"yellow\",\"white\"]},\"mode\":{\"type\":\"string\",\"enum\":[\"static\",\"breathing\",\"gradient\"]}}}",
    Tool.Sensitivity.LOW, Tool.Mode.SILENT,
    null, null, ambientLight));

registry.register(new ToolDefinition(
    "sound_effect_control",
    "控制车内自然音效（白噪音、雨声等）",
    "{\"type\":\"object\",\"properties\":{\"effect\":{\"type\":\"string\",\"enum\":[\"off\",\"white_noise\",\"rain\",\"ocean\",\"stream\",\"birdsong\"]}},\"required\":[\"effect\"]}",
    Tool.Sensitivity.LOW, Tool.Mode.SILENT,
    null, null, soundEffect));
```

- [ ] **Step 4: 更新 seat_control schema**

找到 seat_control 注册，扩展 position 和 action 枚举：

```java
registry.register(new ToolDefinition(
    "seat_control",
    "控制座椅加热/制冷/位置",
    "{\"type\":\"object\",\"properties\":{\"position\":{\"type\":\"string\",\"enum\":[\"driver\",\"passenger\",\"rear_left\",\"rear_right\",\"rear_all\"]},\"action\":{\"type\":\"string\",\"enum\":[\"heating\",\"cooling\",\"move_forward\",\"move_back\",\"flatten\",\"restore\",\"fold\",\"unfold\"]},\"value\":{\"type\":\"integer\",\"minimum\":0,\"maximum\":3}},\"required\":[\"position\",\"action\"]}",
    Tool.Sensitivity.LOW, Tool.Mode.SILENT,
    null, null, seatControl));
```

- [ ] **Step 5: 编译验证**

```powershell
.\gradlew.bat :app:compileReleaseJavaWithJavac --no-daemon
```

---

### Task 7: FunctionCallUseCase 系统提示词追加旅行规则

**Files:**
- Modify: `app/src/main/java/com/example/carchat/domain/usecase/FunctionCallUseCase.java`

- [ ] **Step 1: 在 buildSystemPrompt 中新增旅行场景规则**

在 `buildSystemPrompt()` 方法中，现有家人照顾规则之后、视频搜索规则之前插入：

```java
sb.append("\n");
sb.append("【旅行场景规则】\n");
sb.append("当用户提到露营、星空、户外休息等场景时，你必须：\n");
sb.append("1. seat_control(position=\"driver\",action=\"flatten\") + seat_control(position=\"passenger\",action=\"flatten\") 前排躺平\n");
sb.append("2. seat_control(position=\"rear_all\",action=\"fold\") 后排收起（大床房模式）\n");
sb.append("3. ceiling_screen_control(action=\"on\") 打开吸顶屏\n");
sb.append("4. ambient_light_control(color=\"blue\",mode=\"breathing\") 蓝色呼吸氛围灯\n");
sb.append("5. sound_effect_control(effect=\"white_noise\") 白噪音\n");
sb.append("执行完成后用温暖语气告知用户已完成，并询问是否需要设明早日出闹钟。\n");
sb.append("（闹钟口头确认即可，无需调用工具）\n");
sb.append("\n");
```

插入位置：家人照顾规则之后、视频搜索规则之前。

- [ ] **Step 2: 编译验证**

```powershell
.\gradlew.bat :app:compileReleaseJavaWithJavac --no-daemon
```

---

## 最终验证

```powershell
.\gradlew.bat assembleRelease --no-daemon
```

预期: BUILD SUCCESSFUL
