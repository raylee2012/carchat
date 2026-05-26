# 车辆状态浮窗实现计划

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 在聊天界面上方添加可拖动的深色 HUD 风格车辆状态浮窗，实时反映 VehicleState 数据变化。

**Architecture:** VehicleState 新增 OnStateChangeListener 接口和逐行 getter；FloatingVehiclePanel 监听状态变化并刷新 TextView；MainActivity 通过 Toolbar 按钮 toggle 浮窗。

**Tech Stack:** Java, Android View, ViewBinding, Hilt (@Singleton), OnTouchListener

---

### Task 1: VehicleState 扩展（Listener + 空调 + 逐行 getter）

**Files:**
- Modify: `app/src/test/java/com/example/carchat/domain/model/VehicleStateTest.java`
- Modify: `app/src/main/java/com/example/carchat/domain/model/VehicleState.java`

- [ ] **Step 1: 写新增测试（加到现有测试文件末尾）**

```java
    // ===== 空调 =====
    @Test
    public void defaultAcStatus() {
        assertEquals(24, state.getAcTemperature());
        assertFalse(state.isAcOn());
        assertEquals("auto", state.getAcMode());
        assertEquals(3, state.getAcFanSpeed());
    }

    @Test
    public void setAcControl() {
        state.setAcOn(true);
        state.setAcTemperature(26);
        state.setAcMode("heating");
        state.setAcFanSpeed(5);
        assertTrue(state.isAcOn());
        assertEquals(26, state.getAcTemperature());
        assertEquals("heating", state.getAcMode());
        assertEquals(5, state.getAcFanSpeed());
    }

    @Test
    public void acText() {
        assertTrue(state.getAcText().contains("24"));
        assertTrue(state.getAcText().contains("自动"));
    }

    // ===== 逐行 getter =====
    @Test
    public void batteryText() {
        assertTrue(state.getBatteryText().contains("78%"));
    }

    @Test
    public void rangeText() {
        assertTrue(state.getRangeText().contains("320km"));
    }

    @Test
    public void tireText() {
        assertTrue(state.getTireText().contains("正常"));
    }

    @Test
    public void doorTexts() {
        assertEquals("主驾车门", state.getDoorText(0));
        assertTrue(state.getDoorText(0).contains("关闭已锁"));
        assertEquals("副驾车门", state.getDoorText(1));
        assertEquals("左后车门", state.getDoorText(2));
        assertEquals("右后车门", state.getDoorText(3));
    }

    @Test
    public void doorTextUpdates() {
        state.setDoorLocked("driver", false);
        assertTrue(state.getDoorText(0).contains("关闭解锁"));
    }

    @Test
    public void windowTexts() {
        assertEquals("主驾车窗", state.getWindowText(0));
        assertEquals("副驾车窗", state.getWindowText(1));
        assertEquals("左后车窗", state.getWindowText(2));
        assertEquals("右后车窗", state.getWindowText(3));
        assertTrue(state.getWindowText(0).contains("关闭"));
    }

    @Test
    public void windowTextUpdates() {
        state.setWindow("front_left", true, 50);
        assertTrue(state.getWindowText(0).contains("开启50%"));
    }

    @Test
    public void seatTexts() {
        assertEquals("主驾座椅", state.getSeatText(0));
        assertTrue(state.getSeatText(0).contains("标准"));
        assertEquals("副驾座椅", state.getSeatText(1));
    }

    @Test
    public void wiperTexts() {
        assertEquals("前雨刷", state.getWiperText(0));
        assertEquals("后雨刷", state.getWiperText(1));
    }

    @Test
    public void lightTexts() {
        assertEquals("近光灯", state.getLightText(0));
        assertEquals("远光灯", state.getLightText(1));
        assertEquals("雾灯", state.getLightText(2));
        assertEquals("示宽灯", state.getLightText(3));
        assertEquals("车内灯", state.getLightText(4));
        assertEquals("双闪", state.getLightText(5));
    }

    @Test
    public void mirrorTexts() {
        assertEquals("左后视镜", state.getMirrorText(0));
        assertTrue(state.getMirrorText(0).contains("正常"));
        assertEquals("右后视镜", state.getMirrorText(1));
    }

    // ===== Listener =====
    @Test
    public void listenerNotifiedOnStateChange() {
        final boolean[] called = {false};
        state.setOnStateChangeListener(() -> called[0] = true);
        state.setBattery(50);
        assertTrue(called[0]);
    }

    @Test
    public void listenerNotifiedOnDoorChange() {
        final boolean[] called = {false};
        state.setOnStateChangeListener(() -> called[0] = true);
        state.setDoorLocked("driver", false);
        assertTrue(called[0]);
    }

    @Test
    public void listenerNotifiedOnAcChange() {
        final boolean[] called = {false};
        state.setOnStateChangeListener(() -> called[0] = true);
        state.setAcTemperature(20);
        assertTrue(called[0]);
    }
```

- [ ] **Step 2: 运行测试，预期 RED（新方法不存在）**

```bash
.\gradlew.bat testReleaseUnitTest --tests "com.example.carchat.domain.model.VehicleStateTest"
```

- [ ] **Step 3: 实现 VehicleState 新增内容**

在文件开头新增 interface 定义：
```java
    public interface OnStateChangeListener {
        void onStateChanged();
    }

    private OnStateChangeListener stateChangeListener;

    public void setOnStateChangeListener(OnStateChangeListener listener) {
        this.stateChangeListener = listener;
    }

    private void notifyStateChanged() {
        if (stateChangeListener != null) {
            stateChangeListener.onStateChanged();
        }
    }
```

在**所有 setter 末尾**加 `notifyStateChanged();` 调用。

新增空调字段和方法：
```java
    private boolean acOn = false;
    private int acTemperature = 24;
    private String acMode = "auto";
    private int acFanSpeed = 3;

    public boolean isAcOn() { return acOn; }
    public void setAcOn(boolean acOn) { this.acOn = acOn; notifyStateChanged(); }
    public int getAcTemperature() { return acTemperature; }
    public void setAcTemperature(int acTemperature) { this.acTemperature = acTemperature; notifyStateChanged(); }
    public String getAcMode() { return acMode; }
    public void setAcMode(String acMode) { this.acMode = acMode; notifyStateChanged(); }
    public int getAcFanSpeed() { return acFanSpeed; }
    public void setAcFanSpeed(int acFanSpeed) { this.acFanSpeed = acFanSpeed; notifyStateChanged(); }

    public String getAcText() {
        String modeDesc;
        switch (acMode) {
            case "cooling": modeDesc = "制冷"; break;
            case "heating": modeDesc = "制热"; break;
            case "ventilation": modeDesc = "通风"; break;
            default: modeDesc = "自动"; break;
        }
        return String.format("空调 %s, %d°C, %s, 风量%d档",
            acOn ? "开启" : "关闭", acTemperature, modeDesc, acFanSpeed);
    }
```

新增逐行 getter：
```java
    public String getBatteryText() { return "电量 " + battery + "%"; }
    public String getRangeText() { return "续航 " + range + "km"; }
    public String getTireText() { return "胎压 " + tirePressure; }

    public String getDoorText(int index) {
        String[] names = {"主驾车门", "副驾车门", "左后车门", "右后车门"};
        boolean[] states = {driverDoorLocked, passengerDoorLocked, rearLeftDoorLocked, rearRightDoorLocked};
        return names[index] + " " + (states[index] ? "关闭已锁" : "关闭解锁");
    }

    public String getWindowText(int index) {
        String[] names = {"主驾车窗", "副驾车窗", "左后车窗", "右后车窗"};
        boolean[] open = {frontLeftWindowOpen, frontRightWindowOpen, rearLeftWindowOpen, rearRightWindowOpen};
        int[] pct = {frontLeftWindowPercent, frontRightWindowPercent, rearLeftWindowPercent, rearRightWindowPercent};
        if (!open[index]) return names[index] + " 关闭";
        return names[index] + " " + (pct[index] >= 100 ? "全开" : "开启" + pct[index] + "%");
    }

    public String getSeatText(int index) {
        if (index == 0) return "主驾座椅 " + driverSeatPosition;
        return "副驾座椅 " + passengerSeatPosition;
    }

    public String getWiperText(int index) {
        if (index == 0) return "前雨刷 " + frontWiper;
        return "后雨刷 " + rearWiper;
    }

    public String getLightText(int index) {
        String[] names = {"近光灯", "远光灯", "雾灯", "示宽灯", "车内灯", "双闪"};
        boolean[] states = {lowBeamOn, highBeamOn, fogLightOn, positionLampOn, interiorLightOn, hazardLightOn};
        return names[index] + " " + (states[index] ? "开启" : "关闭");
    }

    public String getMirrorText(int index) {
        String status = index == 0
            ? "左后视镜 " + (leftMirrorFolded ? "折叠" : "正常")
            : "右后视镜 " + (rightMirrorFolded ? "折叠" : "正常");
        return status;
    }
```

- [ ] **Step 4: 运行测试，预期 GREEN（新增 18 tests + 原有 23 = 41 tests PASS）**

```bash
.\gradlew.bat testReleaseUnitTest --tests "com.example.carchat.domain.model.VehicleStateTest"
```

- [ ] **Step 5: 提交**

```bash
git add app/src/test/java/com/example/carchat/domain/model/VehicleStateTest.java app/src/main/java/com/example/carchat/domain/model/VehicleState.java
git commit -m "feat: VehicleState 新增 Listener、空调字段和逐行 getter"
```

---

### Task 2: 浮窗布局 XML + 车控图标

**Files:**
- Create: `app/src/main/res/layout/float_vehicle_panel.xml`
- Create: `app/src/main/res/drawable/ic_car.xml`

- [ ] **Step 1: 创建 float_vehicle_panel.xml**

```xml
<?xml version="1.0" encoding="utf-8"?>
<androidx.cardview.widget.CardView
    xmlns:android="http://schemas.android.com/apk/res/android"
    xmlns:app="http://schemas.android.com/apk/res-auto"
    android:layout_width="280dp"
    android:layout_height="wrap_content"
    app:cardBackgroundColor="#CC1E1E1E"
    app:cardCornerRadius="12dp"
    app:cardElevation="8dp">

    <LinearLayout
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:orientation="vertical">

        <!-- 标题栏 -->
        <LinearLayout
            android:layout_width="match_parent"
            android:layout_height="40dp"
            android:background="#1E1E1E"
            android:gravity="center_vertical"
            android:orientation="horizontal"
            android:paddingStart="12dp"
            android:paddingEnd="4dp">

            <TextView
                android:layout_width="0dp"
                android:layout_height="wrap_content"
                android:layout_weight="1"
                android:text="🚗 车控面板"
                android:textColor="#FFFFFF"
                android:textSize="14sp" />

            <ImageButton
                android:id="@+id/btnClosePanel"
                android:layout_width="36dp"
                android:layout_height="36dp"
                android:background="?attr/selectableItemBackgroundBorderless"
                android:src="@drawable/ic_close"
                android:tint="#757575" />
        </LinearLayout>

        <!-- 滚动内容区 -->
        <ScrollView
            android:layout_width="match_parent"
            android:layout_height="wrap_content"
            android:padding="12dp">

            <LinearLayout
                android:id="@+id/contentContainer"
                android:layout_width="match_parent"
                android:layout_height="wrap_content"
                android:orientation="vertical" />
        </ScrollView>
    </LinearLayout>
</androidx.cardview.widget.CardView>
```

- [ ] **Step 2: 创建 ic_car.xml（Toolbar 车控图标）**

```xml
<?xml version="1.0" encoding="utf-8"?>
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="24dp"
    android:height="24dp"
    android:viewportWidth="24"
    android:viewportHeight="24"
    android:tint="?attr/colorOnSurface">
    <path
        android:fillColor="#FF000000"
        android:pathData="M18.92,6.01C18.72,5.42 18.16,5 17.5,5h-11C5.84,5 5.29,5.42 5.08,6.01L3,12v8c0,0.55 0.45,1 1,1h1c0.55,0 1,-0.45 1,-1v-1h12v1c0,0.55 0.45,1 1,1h1c0.55,0 1,-0.45 1,-1v-8L18.92,6.01zM6.5,16C5.67,16 5,15.33 5,14.5S5.67,13 6.5,13S8,13.67 8,14.5S7.33,16 6.5,16zM17.5,16C16.67,16 16,15.33 16,14.5s0.67,-1.5 1.5,-1.5s1.5,0.67 1.5,1.5S18.33,16 17.5,16zM5,11l1.5,-4.5h11L19,11H5z"/>
</vector>
```

- [ ] **Step 3: 检查 ic_close.xml 是否存在，如不存在则创建**

```bash
Test-Path app/src/main/res/drawable/ic_close.xml
```
如不存在，用 ic_delete.xml 的图案替代（或用 ic_add 的 X 变体）。

- [ ] **Step 4: 编译验证**

```bash
.\gradlew.bat assembleRelease
```
预期: BUILD SUCCESSFUL

- [ ] **Step 5: 提交**

```bash
git add app/src/main/res/layout/float_vehicle_panel.xml app/src/main/res/drawable/ic_car.xml
git commit -m "feat: 添加浮窗布局和车控图标"
```

---

### Task 3: FloatingVehiclePanel 控制器

**Files:**
- Create: `app/src/main/java/com/example/carchat/ui/floatpanel/FloatingVehiclePanel.java`

- [ ] **Step 1: 读现有 MainActivity 的 Toolbar 引用方式**

```bash
git show HEAD:app/src/main/res/layout/activity_main.xml
```
找到 Toolbar 的 id。

- [ ] **Step 2: 创建 FloatingVehiclePanel.java**

```java
package com.example.carchat.ui.floatpanel;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.example.carchat.R;
import com.example.carchat.domain.model.VehicleState;

public class FloatingVehiclePanel {

    private final Context context;
    private final VehicleState vehicleState;
    private View panelView;
    private ViewGroup parentLayout;
    private boolean isShowing = false;
    private float dX, dY;

    public FloatingVehiclePanel(Context context, VehicleState vehicleState) {
        this.context = context;
        this.vehicleState = vehicleState;
    }

    public void init(ViewGroup parent) {
        this.parentLayout = parent;
        panelView = LayoutInflater.from(context).inflate(R.layout.float_vehicle_panel, parent, false);
        panelView.setVisibility(View.GONE);
        parent.addView(panelView, new ViewGroup.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        setupDrag();
        setupCloseButton();
        bindData();
        vehicleState.setOnStateChangeListener(this::bindData);
    }

    public void toggle() {
        if (isShowing) hide(); else show();
    }

    public void show() {
        if (panelView != null) { panelView.setVisibility(View.VISIBLE); isShowing = true; }
    }

    public void hide() {
        if (panelView != null) { panelView.setVisibility(View.GONE); isShowing = false; }
    }

    public boolean isShowing() { return isShowing; }

    private void setupCloseButton() {
        ImageButton btn = panelView.findViewById(R.id.btnClosePanel);
        btn.setOnClickListener(v -> hide());
    }

    private void setupDrag() {
        View titleBar = panelView.findViewById(R.id.btnClosePanel).getParent().getParent() instanceof LinearLayout
            ? ((ViewGroup) panelView).getChildAt(0) : panelView;
        // 使用整个 CardView 作为拖拽手柄
        panelView.setOnTouchListener((v, event) -> {
            switch (event.getAction()) {
                case MotionEvent.ACTION_DOWN:
                    dX = v.getX() - event.getRawX();
                    dY = v.getY() - event.getRawY();
                    return true;
                case MotionEvent.ACTION_MOVE:
                    float newX = event.getRawX() + dX;
                    float newY = event.getRawY() + dY;
                    int maxX = parentLayout.getWidth() - v.getWidth();
                    int maxY = parentLayout.getHeight() - v.getHeight();
                    newX = Math.max(0, Math.min(newX, maxX));
                    newY = Math.max(0, Math.min(newY, maxY));
                    v.animate().x(newX).y(newY).setDuration(0).start();
                    return true;
                default:
                    return false;
            }
        });
    }

    private void bindData() {
        if (panelView == null) return;
        LinearLayout container = panelView.findViewById(R.id.contentContainer);
        container.removeAllViews();

        addRow(container, vehicleState.getBatteryText());
        addRow(container, vehicleState.getRangeText());
        addRow(container, vehicleState.getTireText());
        for (int i = 0; i < 4; i++) addRow(container, vehicleState.getDoorText(i));
        for (int i = 0; i < 4; i++) addRow(container, vehicleState.getWindowText(i));
        for (int i = 0; i < 2; i++) addRow(container, vehicleState.getSeatText(i));
        for (int i = 0; i < 2; i++) addRow(container, vehicleState.getWiperText(i));
        for (int i = 0; i < 6; i++) addRow(container, vehicleState.getLightText(i));
        for (int i = 0; i < 2; i++) addRow(container, vehicleState.getMirrorText(i));
        addRow(container, vehicleState.getAcText());
    }

    private void addRow(LinearLayout container, String text) {
        String[] parts = text.split(" ", 2);
        String label = parts[0];
        String value = parts.length > 1 ? parts[1] : "";

        LinearLayout row = new LinearLayout(context);
        row.setLayoutParams(new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, (int) dpToPx(40)));
        row.setGravity(android.view.Gravity.CENTER_VERTICAL);

        TextView labelView = new TextView(context);
        labelView.setText(label);
        labelView.setTextColor(0xFFFFFFFF);
        labelView.setTextSize(14);

        TextView valueView = new TextView(context);
        valueView.setText(value);
        valueView.setTextColor(0xFF0A84FF);
        valueView.setTextSize(14);

        LinearLayout.LayoutParams lp1 = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT);
        LinearLayout.LayoutParams lp2 = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT);
        lp1.weight = 1;
        lp2.weight = 2;
        labelView.setLayoutParams(lp1);
        valueView.setLayoutParams(lp2);

        row.addView(labelView);
        row.addView(valueView);
        container.addView(row);
    }

    private float dpToPx(float dp) {
        return dp * context.getResources().getDisplayMetrics().density;
    }
}
```

- [ ] **Step 3: 编译验证**

```bash
.\gradlew.bat assembleRelease
```
预期: BUILD SUCCESSFUL

- [ ] **Step 4: 提交**

```bash
git add app/src/main/java/com/example/carchat/ui/floatpanel/FloatingVehiclePanel.java
git commit -m "feat: 添加 FloatingVehiclePanel 浮窗控制器"
```

---

### Task 4: MainActivity 集成 + Toolbar 按钮

**Files:**
- Modify: `app/src/main/java/com/example/carchat/ui/MainActivity.java`
- Modify: `app/src/main/res/layout/activity_main.xml`

- [ ] **Step 1: 读取现有 activity_main.xml 和 MainActivity.java**

```bash
git show HEAD:app/src/main/res/layout/activity_main.xml
git show HEAD:app/src/main/java/com/example/carchat/ui/MainActivity.java
```

- [ ] **Step 2: 在 MainActivity.java 中集成浮窗**

在 `@Inject SessionRepository` 之后加：
```java
    @Inject
    com.example.carchat.domain.model.VehicleState vehicleState;

    private com.example.carchat.ui.floatpanel.FloatingVehiclePanel vehiclePanel;
```

在 `onCreate` 中、`setContentView` 之后加：
```java
        binding.toolbarAddCar.setOnClickListener(v -> {
            if (vehiclePanel == null) {
                vehiclePanel = new com.example.carchat.ui.floatpanel.FloatingVehiclePanel(this, vehicleState);
                vehiclePanel.init(binding.getRoot());
            }
            vehiclePanel.toggle();
        });
```

注意：需要确认 Toolbar 上按钮的 id 名称。如果 activity_main.xml 中没有 icon_car 或类似按钮，需要在 XML 中新增。

- [ ] **Step 3: 修改 activity_main.xml 加车控按钮**

在 Toolbar 所在区域的最右侧加：
```xml
<ImageButton
    android:id="@+id/toolbarAddCar"
    android:layout_width="36dp"
    android:layout_height="36dp"
    android:src="@drawable/ic_car"
    android:background="?attr/selectableItemBackgroundBorderless"
    android:tint="?attr/colorOnSurface"
    android:layout_gravity="center_vertical" />
```

具体位置需根据现有 Toolbar 的实际结构插入。需先读 XML 确认 Toolbar 区域结构。

- [ ] **Step 4: 如果 ic_close 不存在，创建它**

```xml
<?xml version="1.0" encoding="utf-8"?>
<vector xmlns:android="http://schemas.android.com/apk/res/android"
    android:width="24dp"
    android:height="24dp"
    android:viewportWidth="24"
    android:viewportHeight="24"
    android:tint="#FFFFFF">
    <path
        android:fillColor="#FF000000"
        android:pathData="M19,6.41L17.59,5L12,10.59L6.41,5L5,6.41L10.59,12L5,17.59L6.41,19L12,13.41L17.59,19L19,17.59L13.41,12Z"/>
</vector>
```

- [ ] **Step 5: 编译验证**

```bash
.\gradlew.bat assembleRelease
```
预期: BUILD SUCCESSFUL

- [ ] **Step 6: 提交**

```bash
git add app/src/main/java/com/example/carchat/ui/MainActivity.java app/src/main/res/layout/activity_main.xml
git commit -m "feat: MainActivity 集成车控浮窗按钮和 VehicleState 注入"
```

---

### Task 5: 空调 Executor 使用 VehicleState

**Files:**
- Modify: `app/src/main/java/com/example/carchat/domain/usecase/executors/QueryAcStatusExecutor.java`
- Modify: `app/src/main/java/com/example/carchat/domain/usecase/executors/VehicleAcControlExecutor.java`

- [ ] **Step 1: 找到 QueryAcStatusExecutor 并注入 VehicleState**

读文件：`git show HEAD:app/src/main/java/com/example/carchat/domain/usecase/executors/QueryAcStatusExecutor.java`

改为注入 VehicleState，返回 `state.getAcText()`。

```java
package com.example.carchat.domain.usecase.executors;

import com.example.carchat.domain.model.ToolResult;
import com.example.carchat.domain.model.VehicleState;
import com.example.carchat.domain.usecase.ToolExecutor;
import javax.inject.Inject;

public class QueryAcStatusExecutor implements ToolExecutor {
    private final VehicleState state;
    @Inject
    public QueryAcStatusExecutor(VehicleState state) { this.state = state; }
    @Override
    public ToolResult execute(String argumentsJson) throws Exception {
        return new ToolResult(null, "query_ac_status",
            ToolResult.Status.SUCCESS, state.getAcText());
    }
}
```

- [ ] **Step 2: 修改 VehicleAcControlExecutor 写入 VehicleState**

改为注入 VehicleState，解析参数后调用 `state.setAcOn()` 等。

```java
package com.example.carchat.domain.usecase.executors;

import com.example.carchat.domain.model.ToolResult;
import com.example.carchat.domain.model.VehicleState;
import com.example.carchat.domain.usecase.ToolExecutor;
import com.google.gson.Gson;
import com.google.gson.JsonObject;
import javax.inject.Inject;

public class VehicleAcControlExecutor implements ToolExecutor {
    private final VehicleState state;
    private final Gson gson = new Gson();
    @Inject
    public VehicleAcControlExecutor(VehicleState state) { this.state = state; }
    @Override
    public ToolResult execute(String argumentsJson) throws Exception {
        JsonObject args = gson.fromJson(argumentsJson, JsonObject.class);
        boolean on = args.has("on") && args.get("on").getAsBoolean();
        int temp = args.has("temperature") ? args.get("temperature").getAsInt() : 24;
        String mode = args.has("mode") ? args.get("mode").getAsString() : "auto";
        int fan = args.has("fan_speed") ? args.get("fan_speed").getAsInt() : 3;
        state.setAcOn(on);
        state.setAcTemperature(temp);
        state.setAcMode(mode);
        state.setAcFanSpeed(fan);
        return new ToolResult(null, "vehicle_ac_control", ToolResult.Status.SUCCESS,
            state.getAcText());
    }
}
```

- [ ] **Step 3: 编译 + 测试验证**

```bash
.\gradlew.bat assembleRelease
.\gradlew.bat testReleaseUnitTest --tests "com.example.carchat.domain.usecase.executors.ControlExecutorsTest"
.\gradlew.bat testReleaseUnitTest --tests "com.example.carchat.domain.usecase.executors.QueryExecutorsTest"
```

- [ ] **Step 4: 提交**

```bash
git add app/src/main/java/com/example/carchat/domain/usecase/executors/QueryAcStatusExecutor.java app/src/main/java/com/example/carchat/domain/usecase/executors/VehicleAcControlExecutor.java
git commit -m "feat: 空调 Executor 接入 VehicleState 共享状态"
```

---

### Task 6: 全量验证

- [ ] **Step 1: Clean build + 全量测试**

```bash
.\gradlew.bat clean assembleRelease
.\gradlew.bat testReleaseUnitTest --tests "com.example.carchat.domain.model.VehicleStateTest"
.\gradlew.bat testReleaseUnitTest --tests "com.example.carchat.domain.usecase.executors.QueryExecutorsTest"
.\gradlew.bat testReleaseUnitTest --tests "com.example.carchat.domain.usecase.executors.ControlExecutorsTest"
```
预期: BUILD SUCCESSFUL + 所有测试 PASS
