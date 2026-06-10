# 车辆控制中心扁平化改造 实现计划

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 将车辆控制中心从 4 Tab 切换改为单屏 3 区段平铺滚动，删除门窗 Tab，统一分段按钮 UI

**Architecture:** VehicleControlSheet 直接渲染 3 个 LinearLayout 区段（Power/Comfort/Lights）在 ScrollView 中，每个区段自行管理其 View 创建和刷新

**Tech Stack:** Java, Android XML Layout, Hilt, VehicleState (singleton)

**工作目录:** `.worktrees/flatten-vehicle-control`

---

### Task 1: 删除门窗 Tab 相关 UI 文件

**Files:**
- Delete: `app/src/main/java/com/example/carchat/ui/floatpanel/DoorsTabView.java`
- Delete: `app/src/main/res/layout/sheet_tab_doors.xml`

- [ ] **Step 1: 删除 DoorsTabView.java**

```bash
Remove-Item -LiteralPath "app\src\main\java\com\example\carchat\ui\floatpanel\DoorsTabView.java"
```

- [ ] **Step 2: 删除 sheet_tab_doors.xml**

```bash
Remove-Item -LiteralPath "app\src\main\res\layout\sheet_tab_doors.xml"
```

- [ ] **Step 3: 提交**

```bash
git add -A
git commit -m "删除门窗Tab UI：移除DoorsTabView和sheet_tab_doors.xml"
```

---

### Task 2: 删除门窗/车窗/雨刷/后视镜的 SET 工具执行器

**Files:**
- Delete: `app/src/main/java/com/example/carchat/domain/usecase/executors/DoorControlExecutor.java`
- Delete: `app/src/main/java/com/example/carchat/domain/usecase/executors/WindowControlExecutor.java`
- Delete: `app/src/main/java/com/example/carchat/domain/usecase/executors/WiperControlExecutor.java`
- Delete: `app/src/main/java/com/example/carchat/domain/usecase/executors/MirrorControlExecutor.java`

- [ ] **Step 1: 删除 4 个 SET 执行器文件**

```bash
Remove-Item -LiteralPath "app\src\main\java\com\example\carchat\domain\usecase\executors\DoorControlExecutor.java"
Remove-Item -LiteralPath "app\src\main\java\com\example\carchat\domain\usecase\executors\WindowControlExecutor.java"
Remove-Item -LiteralPath "app\src\main\java\com\example\carchat\domain\usecase\executors\WiperControlExecutor.java"
Remove-Item -LiteralPath "app\src\main\java\com\example\carchat\domain\usecase\executors\MirrorControlExecutor.java"
```

- [ ] **Step 2: 提交**

```bash
git add -A
git commit -m "删除门窗SET工具执行器：DoorControl, WindowControl, WiperControl, MirrorControl"
```

---

### Task 3: 修改 ToolModule — 取消 4 个 SET 工具注册并修改 seat_control schema

**Files:**
- Modify: `app/src/main/java/com/example/carchat/di/ToolModule.java`

- [ ] **Step 1: 修改 provideToolRegistry 方法签名，移除 4 个 SET 执行器参数**

找到方法签名中的以下参数，全部删除：
```java
            DoorControlExecutor doorControl,
            WindowControlExecutor windowControl,
            WiperControlExecutor wiperControl,
            MirrorControlExecutor mirrorControl,
```

- [ ] **Step 2: 删除 4 个 SET 工具的 registry.register() 调用**

删除以下 4 段注册代码：
```java
        registry.register(new ToolDefinition(
            "door_control",
            ...
            null, null, doorControl));

        registry.register(new ToolDefinition(
            "window_control",
            ...
            null, null, windowControl));

        registry.register(new ToolDefinition(
            "wiper_control",
            ...
            null, null, wiperControl));

        registry.register(new ToolDefinition(
            "mirror_control",
            ...
            null, null, mirrorControl));
```

- [ ] **Step 3: 修改 seat_control 的 schema，移除位置移动动作**

将 `seat_control` 注册中的 action enum 从：
```java
"action\":{\"type\":\"string\",\"enum\":[\"heating\",\"cooling\",\"move_forward\",\"move_back\",\"flatten\",\"restore\",\"fold\",\"unfold\"]}
```
改为：
```java
"action\":{\"type\":\"string\",\"enum\":[\"heating\",\"cooling\",\"fold\",\"unfold\"]}
```
同时将描述从 `"控制座椅加热/制冷/位置"` 改为 `"控制座椅加热/制冷/折叠"`

- [ ] **Step 4: 删除不再使用的 import**

删除以下 import 行：
```java
import com.example.carchat.domain.usecase.executors.DoorControlExecutor;
import com.example.carchat.domain.usecase.executors.WindowControlExecutor;
import com.example.carchat.domain.usecase.executors.WiperControlExecutor;
import com.example.carchat.domain.usecase.executors.MirrorControlExecutor;
```

- [ ] **Step 5: 提交**

```bash
git add -A
git commit -m "ToolModule：取消门窗SET工具注册，修改seat_control schema移除位置移动动作"
```

---

### Task 4: 修改 SeatControlExecutor — 移除位置移动处理

**Files:**
- Modify: `app/src/main/java/com/example/carchat/domain/usecase/executors/SeatControlExecutor.java`

- [ ] **Step 1: 修改 execute 方法，移除 move 相关 case**

在 execute 方法中，删除对 `"move_forward"`, `"move_back"`, `"flatten"`, `"restore"` 的处理分支。将 action 的 switch/if-else 简化，仅保留 heating、cooling、fold、unfold 四个分支。

如果原来使用了 `state.setSeatPosition()` 调用，将其删除。

参考当前文件内容（从 git 恢复）：

修改后 execute 方法只处理 4 个 action：heating, cooling, fold, unfold。其余 action 返回 error。

- [ ] **Step 2: 提交**

```bash
git add -A
git commit -m "SeatControlExecutor：移除座椅位置移动相关处理(forward/back/flatten/restore)"
```

---

### Task 5: 重写 sheet_vehicle_control.xml 布局

**Files:**
- Modify: `app/src/main/res/layout/sheet_vehicle_control.xml`

- [ ] **Step 1: 替换整个布局文件**

将整个文件替换为以下内容：

```xml
<?xml version="1.0" encoding="utf-8"?>
<LinearLayout xmlns:android="http://schemas.android.com/apk/res/android"
    android:layout_width="match_parent"
    android:layout_height="wrap_content"
    android:orientation="vertical"
    android:background="@drawable/sheet_rounded_top">

    <!-- Title bar -->
    <LinearLayout
        android:layout_width="match_parent"
        android:layout_height="48dp"
        android:gravity="center_vertical"
        android:orientation="horizontal"
        android:paddingStart="16dp"
        android:paddingEnd="8dp"
        android:background="@color/surface">

        <TextView
            android:layout_width="0dp"
            android:layout_height="wrap_content"
            android:layout_weight="1"
            android:text="@string/vehicle_control_center"
            android:textSize="16sp"
            android:textStyle="bold"
            android:textColor="@color/text_primary" />

        <ImageButton
            android:id="@+id/btnCloseSheet"
            android:layout_width="40dp"
            android:layout_height="40dp"
            android:background="?attr/selectableItemBackgroundBorderless"
            android:src="@drawable/ic_close"
            android:tint="@color/text_secondary"
            android:contentDescription="@string/close" />
    </LinearLayout>

    <!-- Scrollable content with 3 sections -->
    <ScrollView
        android:layout_width="match_parent"
        android:layout_height="400dp"
        android:background="@color/background"
        android:fillViewport="false">

        <LinearLayout
            android:id="@+id/sectionsContainer"
            android:layout_width="match_parent"
            android:layout_height="wrap_content"
            android:orientation="vertical"
            android:padding="16dp" />
    </ScrollView>
</LinearLayout>
```

- [ ] **Step 2: 提交**

```bash
git add -A
git commit -m "重写sheet_vehicle_control.xml：TabLayout改为ScrollView+3区段容器"
```

---

### Task 6: 修改 sheet_tab_power.xml — 缩小仪表盘

**Files:**
- Modify: `app/src/main/res/layout/sheet_tab_power.xml`

- [ ] **Step 1: 将仪表盘尺寸从 80dp 改为 56dp**

找到 `gaugeBatteryLarge` 的 `layout_width` 和 `layout_height`，从 `80dp` 改为 `56dp`。

```xml
<com.example.carchat.ui.common.VehicleGaugeView
    android:id="@+id/gaugeBatteryLarge"
    android:layout_width="56dp"
    android:layout_height="56dp"
    android:layout_gravity="center" />
```

- [ ] **Step 2: 提交**

```bash
git add -A
git commit -m "动力区仪表盘尺寸缩小：80dp→56dp适配平铺布局"
```

---

### Task 7: 重写 sheet_tab_comfort.xml — 全部 segment buttons

**Files:**
- Modify: `app/src/main/res/layout/sheet_tab_comfort.xml`

- [ ] **Step 1: 替换整个布局文件**

将整个文件替换为以下内容（所有控件改为动态容器，由 ComfortTabView 代码填充 segment buttons）：

```xml
<?xml version="1.0" encoding="utf-8"?>
<LinearLayout xmlns:android="http://schemas.android.com/apk/res/android"
    android:layout_width="match_parent"
    android:layout_height="wrap_content"
    android:orientation="vertical">

    <!-- 空调开关 -->
    <LinearLayout
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:gravity="center_vertical"
        android:orientation="horizontal"
        android:paddingVertical="6dp">
        <TextView
            android:layout_width="0dp"
            android:layout_height="wrap_content"
            android:layout_weight="1"
            android:text="@string/ac_switch"
            android:textColor="@color/text_primary"
            android:textSize="14sp" />
        <LinearLayout
            android:id="@+id/acSwitchContainer"
            android:layout_width="wrap_content"
            android:layout_height="wrap_content"
            android:orientation="horizontal" />
    </LinearLayout>

    <!-- 温度（保留 +/-） -->
    <LinearLayout
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:gravity="center_vertical"
        android:orientation="horizontal"
        android:paddingVertical="6dp">
        <TextView
            android:layout_width="0dp"
            android:layout_height="wrap_content"
            android:layout_weight="1"
            android:text="@string/ac_temperature"
            android:textColor="@color/text_primary"
            android:textSize="14sp" />
        <Button
            android:id="@+id/btnTempDown"
            android:layout_width="40dp"
            android:layout_height="40dp"
            android:text="−"
            android:textSize="18sp" />
        <TextView
            android:id="@+id/tvTemp"
            android:layout_width="wrap_content"
            android:layout_height="wrap_content"
            android:layout_marginHorizontal="12dp"
            android:text="24°C"
            android:textColor="@color/text_primary"
            android:textSize="16sp" />
        <Button
            android:id="@+id/btnTempUp"
            android:layout_width="40dp"
            android:layout_height="40dp"
            android:text="+"
            android:textSize="18sp" />
    </LinearLayout>

    <!-- 模式 -->
    <LinearLayout
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:gravity="center_vertical"
        android:orientation="horizontal"
        android:paddingVertical="6dp">
        <TextView
            android:layout_width="0dp"
            android:layout_height="wrap_content"
            android:layout_weight="1"
            android:text="@string/ac_mode_label"
            android:textColor="@color/text_primary"
            android:textSize="14sp" />
        <LinearLayout
            android:id="@+id/acModeContainer"
            android:layout_width="wrap_content"
            android:layout_height="wrap_content"
            android:orientation="horizontal" />
    </LinearLayout>

    <!-- 风量 -->
    <LinearLayout
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:gravity="center_vertical"
        android:orientation="horizontal"
        android:paddingVertical="6dp">
        <TextView
            android:layout_width="0dp"
            android:layout_height="wrap_content"
            android:layout_weight="1"
            android:text="@string/ac_fan_speed"
            android:textColor="@color/text_primary"
            android:textSize="14sp" />
        <LinearLayout
            android:id="@+id/acFanContainer"
            android:layout_width="wrap_content"
            android:layout_height="wrap_content"
            android:orientation="horizontal" />
    </LinearLayout>

    <View
        android:layout_width="match_parent"
        android:layout_height="1dp"
        android:layout_marginVertical="12dp"
        android:background="@color/divider" />

    <!-- 主驾加热 -->
    <LinearLayout
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:gravity="center_vertical"
        android:orientation="horizontal"
        android:paddingVertical="6dp">
        <TextView
            android:layout_width="0dp"
            android:layout_height="wrap_content"
            android:layout_weight="1"
            android:text="主驾 加热"
            android:textColor="@color/text_primary"
            android:textSize="14sp" />
        <LinearLayout
            android:id="@+id/driverHeatContainer"
            android:layout_width="wrap_content"
            android:layout_height="wrap_content"
            android:orientation="horizontal" />
    </LinearLayout>

    <!-- 副驾加热 -->
    <LinearLayout
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:gravity="center_vertical"
        android:orientation="horizontal"
        android:paddingVertical="6dp">
        <TextView
            android:layout_width="0dp"
            android:layout_height="wrap_content"
            android:layout_weight="1"
            android:text="副驾 加热"
            android:textColor="@color/text_primary"
            android:textSize="14sp" />
        <LinearLayout
            android:id="@+id/passengerHeatContainer"
            android:layout_width="wrap_content"
            android:layout_height="wrap_content"
            android:orientation="horizontal" />
    </LinearLayout>

    <!-- 后排（只读） -->
    <LinearLayout
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:gravity="center_vertical"
        android:orientation="horizontal"
        android:paddingVertical="6dp">
        <TextView
            android:layout_width="0dp"
            android:layout_height="wrap_content"
            android:layout_weight="1"
            android:text="后排"
            android:textColor="@color/text_primary"
            android:textSize="14sp" />
        <TextView
            android:id="@+id/tvRearSeats"
            android:layout_width="wrap_content"
            android:layout_height="wrap_content"
            android:text="左后: 标准  右后: 标准"
            android:textColor="@color/text_secondary"
            android:textSize="14sp" />
    </LinearLayout>

    <View
        android:layout_width="match_parent"
        android:layout_height="1dp"
        android:layout_marginVertical="12dp"
        android:background="@color/divider" />

    <!-- 吸顶屏 -->
    <LinearLayout
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:gravity="center_vertical"
        android:orientation="horizontal"
        android:paddingVertical="6dp">
        <TextView
            android:layout_width="0dp"
            android:layout_height="wrap_content"
            android:layout_weight="1"
            android:text="吸顶屏"
            android:textColor="@color/text_primary"
            android:textSize="14sp" />
        <LinearLayout
            android:id="@+id/ceilingScreenContainer"
            android:layout_width="wrap_content"
            android:layout_height="wrap_content"
            android:orientation="horizontal" />
    </LinearLayout>

    <View
        android:layout_width="match_parent"
        android:layout_height="1dp"
        android:layout_marginVertical="12dp"
        android:background="@color/divider" />

    <!-- 音效 -->
    <LinearLayout
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:gravity="center_vertical"
        android:orientation="horizontal"
        android:paddingVertical="6dp">
        <TextView
            android:layout_width="0dp"
            android:layout_height="wrap_content"
            android:layout_weight="1"
            android:text="音效"
            android:textColor="@color/text_primary"
            android:textSize="14sp" />
        <LinearLayout
            android:id="@+id/soundEffectContainer"
            android:layout_width="wrap_content"
            android:layout_height="wrap_content"
            android:orientation="horizontal" />
    </LinearLayout>
</LinearLayout>
```

- [ ] **Step 2: 提交**

```bash
git add -A
git commit -m "重写sheet_tab_comfort.xml：全部改用动态segment buttons容器"
```

---

### Task 8: 修改 sheet_tab_lights.xml — 氛围灯颜色 3 选项

**Files:**
- Modify: `app/src/main/res/layout/sheet_tab_lights.xml`

- [ ] **Step 1: 确保布局不变，仅由 LightsTabView 代码控制选项数量**

此文件不需要修改，选项数量由 LightsTabView.java 运行时控制。

- [ ] **Step 2: 跳过提交（无变更）**

---

### Task 9: 重写 ComfortTabView — 全部 segment buttons

**Files:**
- Modify: `app/src/main/java/com/example/carchat/ui/floatpanel/ComfortTabView.java`

- [ ] **Step 1: 完整替换 ComfortTabView.java**

用以下完整代码替换：

```java
package com.example.carchat.ui.floatpanel;

import android.content.Context;
import android.util.TypedValue;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.example.carchat.R;
import com.example.carchat.domain.model.VehicleState;

public class ComfortTabView extends LinearLayout {
    private final VehicleState vehicleState;
    private TextView tvTemp, tvRearSeats;
    private LinearLayout acSwitchContainer, acModeContainer, acFanContainer;
    private LinearLayout driverHeatContainer, passengerHeatContainer;
    private LinearLayout ceilingScreenContainer, soundEffectContainer;

    public ComfortTabView(Context context, VehicleState vehicleState) {
        super(context);
        this.vehicleState = vehicleState;
        init();
    }

    private void init() {
        inflate(getContext(), R.layout.sheet_tab_comfort, this);
        setLayoutParams(new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT));

        tvTemp = findViewById(R.id.tvTemp);
        Button btnTempDown = findViewById(R.id.btnTempDown);
        Button btnTempUp = findViewById(R.id.btnTempUp);
        tvRearSeats = findViewById(R.id.tvRearSeats);

        acSwitchContainer = findViewById(R.id.acSwitchContainer);
        acModeContainer = findViewById(R.id.acModeContainer);
        acFanContainer = findViewById(R.id.acFanContainer);
        driverHeatContainer = findViewById(R.id.driverHeatContainer);
        passengerHeatContainer = findViewById(R.id.passengerHeatContainer);
        ceilingScreenContainer = findViewById(R.id.ceilingScreenContainer);
        soundEffectContainer = findViewById(R.id.soundEffectContainer);

        btnTempDown.setOnClickListener(v -> {
            int t = vehicleState.getAcTemperature();
            if (t > 16) vehicleState.setAcTemperature(t - 1);
            refresh();
        });
        btnTempUp.setOnClickListener(v -> {
            int t = vehicleState.getAcTemperature();
            if (t < 30) vehicleState.setAcTemperature(t + 1);
            refresh();
        });

        refresh();
    }

    public void refresh() {
        tvTemp.setText(vehicleState.getAcTemperature() + "°C");

        // 空调开关
        buildTwoButtons(acSwitchContainer,
            "关", "开",
            !vehicleState.isAcOn(), vehicleState.isAcOn(),
            () -> { vehicleState.setAcOn(false); refresh(); },
            () -> { vehicleState.setAcOn(true); refresh(); });

        // 模式
        String mode = vehicleState.getAcMode();
        buildThreeButtons(acModeContainer,
            new String[]{"自动", "制冷", "制热"},
            new String[]{"auto", "cooling", "heating"},
            new boolean[]{mode.equals("auto"), mode.equals("cooling"), mode.equals("heating")},
            m -> { vehicleState.setAcMode(m); refresh(); });

        // 风量
        int fan = vehicleState.getAcFanSpeed();
        buildThreeButtons(acFanContainer,
            new String[]{"低", "中", "高"},
            new String[]{"1", "4", "7"},
            new boolean[]{fan <= 2, fan >= 3 && fan <= 5, fan >= 6},
            v -> { vehicleState.setAcFanSpeed(Integer.parseInt(v)); refresh(); });

        // 主驾加热
        int dh = getDriverHeat();
        buildThreeButtons(driverHeatContainer,
            new String[]{"关", "低", "高"},
            new String[]{"0", "1", "3"},
            new boolean[]{dh == 0, dh == 1, dh >= 2},
            v -> { vehicleState.setSeatHeating("driver", Integer.parseInt(v)); refresh(); });

        // 副驾加热
        int ph = getPassengerHeat();
        buildThreeButtons(passengerHeatContainer,
            new String[]{"关", "低", "高"},
            new String[]{"0", "1", "3"},
            new boolean[]{ph == 0, ph == 1, ph >= 2},
            v -> { vehicleState.setSeatHeating("passenger", Integer.parseInt(v)); refresh(); });

        // 后排
        String seatStatus = vehicleState.getSeatStatus();
        tvRearSeats.setText(seatStatus.contains("左后:")
            ? seatStatus.substring(seatStatus.indexOf("左后:"))
            : "左后: 标准, 右后: 标准");

        // 吸顶屏
        buildTwoButtons(ceilingScreenContainer,
            "关", "开",
            !vehicleState.isCeilingScreenOn(), vehicleState.isCeilingScreenOn(),
            () -> { vehicleState.setCeilingScreenOn(false); refresh(); },
            () -> { vehicleState.setCeilingScreenOn(true); refresh(); });

        // 音效
        String sfx = vehicleState.getSoundEffect();
        buildThreeButtons(soundEffectContainer,
            new String[]{"关闭", "白噪音", "海浪"},
            new String[]{"off", "white_noise", "ocean"},
            new boolean[]{sfx.equals("off"), sfx.equals("white_noise"), sfx.equals("ocean")},
            v -> { vehicleState.setSoundEffect(v); refresh(); });
    }

    private void buildTwoButtons(LinearLayout container,
            String label0, String label1,
            boolean active0, boolean active1,
            Runnable cb0, Runnable cb1) {
        container.removeAllViews();
        container.addView(createSegmentButton(label0, active0, cb0));
        container.addView(createSegmentButton(label1, active1, cb1));
    }

    private void buildThreeButtons(LinearLayout container,
            String[] labels, String[] values, boolean[] active,
            java.util.function.Consumer<String> callback) {
        container.removeAllViews();
        for (int i = 0; i < 3; i++) {
            final String val = values[i];
            Button btn = createSegmentButton(labels[i], active[i], () -> callback.accept(val));
            container.addView(btn);
        }
    }

    private Button createSegmentButton(String text, boolean isActive, Runnable onClick) {
        Button btn = new Button(getContext(), null, 0, android.R.style.Widget_Material_Button_Borderless);
        btn.setText(text);
        btn.setTextSize(10);
        btn.setAllCaps(false);
        btn.setSingleLine(true);
        btn.setPadding(0, 0, 0, 0);
        btn.setMinWidth((int) dpToPx(44));
        btn.setMinHeight((int) dpToPx(28));
        LayoutParams lp = new LayoutParams(LayoutParams.WRAP_CONTENT, (int) dpToPx(28));
        lp.leftMargin = (int) dpToPx(3);
        btn.setLayoutParams(lp);

        if (isActive) {
            btn.setBackgroundResource(R.drawable.bg_toggle_active);
            btn.setTextColor(getContext().getColor(android.R.color.white));
        } else {
            btn.setBackgroundResource(R.drawable.bg_toggle_inactive);
            btn.setTextColor(getContext().getColor(R.color.text_secondary));
        }
        btn.setOnClickListener(v -> onClick.run());
        return btn;
    }

    private float dpToPx(float dp) {
        return TypedValue.applyDimension(TypedValue.COMPLEX_UNIT_DIP, dp, getContext().getResources().getDisplayMetrics());
    }

    private int getDriverHeat() {
        String s = vehicleState.getSeatStatus();
        int idx = s.indexOf("主驾座椅");
        if (idx < 0) return 0;
        int hi = s.indexOf("加热:", idx);
        if (hi < 0) return 0;
        String sub = s.substring(hi + 3).trim();
        if (sub.startsWith("关闭") || sub.startsWith("0")) return 0;
        try { return Integer.parseInt(sub.substring(0, 1)); } catch (NumberFormatException e) { return 0; }
    }

    private int getPassengerHeat() {
        String s = vehicleState.getSeatStatus();
        int idx = s.indexOf("副驾座椅");
        if (idx < 0) return 0;
        int hi = s.indexOf("加热:", idx);
        if (hi < 0) return 0;
        String sub = s.substring(hi + 3).trim();
        if (sub.startsWith("关闭") || sub.startsWith("0")) return 0;
        try { return Integer.parseInt(sub.substring(0, 1)); } catch (NumberFormatException e) { return 0; }
    }
}
```

- [ ] **Step 2: 提交**

```bash
git add -A
git commit -m "重写ComfortTabView：全部Spinner/Switch改segment buttons，温度保留+/-，座椅位置移除"
```

---

### Task 10: 修改 LightsTabView — 氛围灯颜色 7→3

**Files:**
- Modify: `app/src/main/java/com/example/carchat/ui/floatpanel/LightsTabView.java`

- [ ] **Step 1: 修改氛围灯颜色数组**

在 `refresh()` 方法中，找到氛围灯颜色定义：

将：
```java
String[] colors = {"off", "red", "blue", "green", "purple", "yellow", "white"};
String[] colorLabels = {"关闭", "红", "蓝", "绿", "紫", "黄", "白"};
```

改为：
```java
String[] colors = {"off", "red", "blue"};
String[] colorLabels = {"关闭", "红", "蓝"};
```

- [ ] **Step 2: 提交**

```bash
git add -A
git commit -m "LightsTabView：氛围灯颜色从7选项减为3选项(关闭/红/蓝)"
```

---

### Task 11: 重写 VehicleControlSheet — 去掉 TabLayout，3 区段平铺

**Files:**
- Modify: `app/src/main/java/com/example/carchat/ui/floatpanel/VehicleControlSheet.java`

- [ ] **Step 1: 完整替换 VehicleControlSheet.java**

用以下完整代码替换：

```java
package com.example.carchat.ui.floatpanel;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.example.carchat.R;
import com.example.carchat.domain.model.VehicleState;

public class VehicleControlSheet {

    private final Context context;
    private final VehicleState vehicleState;
    private View sheetView;
    private LinearLayout sectionsContainer;
    private PowerTabView powerView;
    private ComfortTabView comfortView;
    private LightsTabView lightsView;
    private VehicleState.OnStateChangeListener stateListener;
    private Runnable dismissListener;

    public VehicleControlSheet(Context context, VehicleState vehicleState) {
        this.context = context;
        this.vehicleState = vehicleState;
    }

    public void setOnDismissListener(Runnable listener) {
        this.dismissListener = listener;
    }

    public View createView() {
        android.view.ContextThemeWrapper themedCtx = new android.view.ContextThemeWrapper(context, R.style.Theme_CarChat);
        sheetView = LayoutInflater.from(themedCtx)
            .inflate(R.layout.sheet_vehicle_control, null);

        ImageButton btnClose = sheetView.findViewById(R.id.btnCloseSheet);
        btnClose.setOnClickListener(v -> {
            if (dismissListener != null) dismissListener.run();
        });

        sectionsContainer = sheetView.findViewById(R.id.sectionsContainer);

        addSection(sectionsContainer, "动力");
        powerView = new PowerTabView(themedCtx, vehicleState);
        sectionsContainer.addView(powerView);

        addDivider(sectionsContainer);

        addSection(sectionsContainer, "舒适");
        comfortView = new ComfortTabView(themedCtx, vehicleState);
        sectionsContainer.addView(comfortView);

        addDivider(sectionsContainer);

        addSection(sectionsContainer, "灯光");
        lightsView = new LightsTabView(themedCtx, vehicleState);
        sectionsContainer.addView(lightsView);

        return sheetView;
    }

    private void addSection(LinearLayout parent, String title) {
        TextView tv = new TextView(context);
        tv.setText(title);
        tv.setTextColor(context.getColor(R.color.text_primary));
        tv.setTextSize(16);
        tv.setTypeface(null, android.graphics.Typeface.BOLD);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp.bottomMargin = (int) dpToPx(8);
        tv.setLayoutParams(lp);
        parent.addView(tv);
    }

    private void addDivider(LinearLayout parent) {
        View divider = new View(context);
        divider.setBackgroundColor(context.getColor(R.color.divider));
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, 1);
        lp.topMargin = (int) dpToPx(12);
        lp.bottomMargin = (int) dpToPx(12);
        divider.setLayoutParams(lp);
        parent.addView(divider);
    }

    public void attach() {
        stateListener = () -> {
            if (powerView != null) powerView.refresh();
            if (comfortView != null) comfortView.refresh();
            if (lightsView != null) lightsView.refresh();
        };
        vehicleState.addOnStateChangeListener(stateListener);
    }

    public void detach() {
        if (stateListener != null) {
            vehicleState.removeOnStateChangeListener(stateListener);
        }
    }

    private float dpToPx(float dp) {
        return dp * context.getResources().getDisplayMetrics().density;
    }
}
```

- [ ] **Step 2: 提交**

```bash
git add -A
git commit -m "重写VehicleControlSheet：去掉TabLayout，ScrollView内3区段平铺(动力/舒适/灯光)"
```

---

### Task 12: 修改浮动面板 — 删除车门行

**Files:**
- Modify: `app/src/main/res/layout/float_vehicle_panel.xml`
- Modify: `app/src/main/java/com/example/carchat/ui/floatpanel/FloatingVehiclePanel.java`

- [ ] **Step 1: 删除 float_vehicle_panel.xml 中的车门行**

删除以下内容：
```xml
                <TextView
                    android:id="@+id/tvDoor"
                    android:layout_width="match_parent"
                    android:layout_height="wrap_content"
                    android:text="@string/vehicle_door_all_locked"
                    android:textSize="12sp"
                    android:textColor="@color/text_primary"
                    android:singleLine="true"
                    android:ellipsize="marquee"
                    android:marqueeRepeatLimit="marquee_forever" />
```

- [ ] **Step 2: 修改 FloatingVehiclePanel.java**

删除所有对 `tvDoor` 的引用（findViewById、setText 等调用）。

- [ ] **Step 3: 提交**

```bash
git add -A
git commit -m "浮动面板：删除车门状态行"
```

---

### Task 13: 编译验证

**Files:** 无

- [ ] **Step 1: 运行 assembleRelease 编译验证**

```bash
.\gradlew.bat assembleRelease
```

- [ ] **Step 2: 检查编译结果**

Expected: BUILD SUCCESSFUL

如果编译失败，根据错误信息修复，不提交修复代码，统一在最后提交。

---

### Task 14: 编译修复（如需要）+ 最终验证

**Files:** 根据编译错误而定

- [ ] **Step 1: 修复编译错误**

根据 assembleRelease 的错误输出修复代码。

- [ ] **Step 2: 重新编译**

```bash
.\gradlew.bat assembleRelease
```

- [ ] **Step 3: 最终提交（如有修复）**

```bash
git add -A
git commit -m "编译修复"
```

---

## 完成验证

全部 Task 完成后：

1. 运行 `.\gradlew.bat assembleRelease` 确保 BUILD SUCCESSFUL
2. 检查 `git status` 确认无未提交变更
3. 报告用户验证
