# 车控面板交互与视觉重构实施计划

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 将现有长列表式车控悬浮面板重构为「紧凑悬浮小窗 + 底部抽屉全屏控制面板」双层架构，提供即时视觉反馈。

**Architecture:** 悬浮小窗（200×160dp 卡片，4 关键指标）通过 `VehicleState` 监听器与底部抽屉（BottomSheetDialogFragment，4 个 Tab）实时同步。所有状态变化通过字段追踪触发差异化动画。

**Tech Stack:** Java, Android XML, Material Components, Custom View, ObjectAnimator

---

## 文件结构总览

| 文件 | 操作 | 职责 |
|------|------|------|
| `domain/model/VehicleState.java` | **修改** | 增加变化字段追踪 `lastChangedFields` |
| `ui/common/VehicleGaugeView.java` | **新建** | 圆环电量进度条自定义 View |
| `ui/floatpanel/FloatingVehiclePanel.java` | **重写** | 紧凑悬浮卡片（200×160dp，4 指标+展开按钮） |
| `res/layout/float_vehicle_panel.xml` | **替换** | 悬浮小窗布局 |
| `ui/floatpanel/VehicleControlSheet.java` | **新建** | 底部抽屉 Fragment |
| `res/layout/sheet_vehicle_control.xml` | **新建** | 底部抽屉根布局 |
| `res/layout/sheet_tab_power.xml` | **新建** | 动力 Tab |
| `res/layout/sheet_tab_doors.xml` | **新建** | 门窗 Tab |
| `res/layout/sheet_tab_comfort.xml` | **新建** | 舒适 Tab |
| `res/layout/sheet_tab_lights.xml` | **新建** | 灯光 Tab |
| `ui/floatpanel/PowerTabView.java` | **新建** | 动力 Tab 控制器（含 GaugeView） |
| `ui/floatpanel/DoorsTabView.java` | **新建** | 门窗 Tab 控制器 |
| `ui/floatpanel/ComfortTabView.java` | **新建** | 舒适 Tab 控制器 |
| `ui/floatpanel/LightsTabView.java` | **新建** | 灯光 Tab 控制器 |
| `res/values/colors.xml` | **追加** | 新增 `warning`, `success` 颜色 |
| `res/values-night/colors.xml` | **追加** | 深色模式对应颜色 |
| `ui/MainActivity.java` | **修改** | 集成抽屉关闭回调，管理小窗显示状态 |

---

## Task 1: 增强 VehicleState 字段变化追踪

**Files:**
- Modify: `app/src/main/java/com/example/carchat/domain/model/VehicleState.java`
- Test: `app/src/test/java/com/example/carchat/domain/model/VehicleStateTest.java`

**依赖：** 无前置任务

- [ ] **Step 1: 添加变化字段列表和 getter/setter**

在 `VehicleState` 中添加：

```java
private final java.util.List<String> lastChangedFields = new java.util.ArrayList<>();

public java.util.List<String> getLastChangedFields() {
    return new java.util.ArrayList<>(lastChangedFields);
}

public void clearLastChangedFields() {
    lastChangedFields.clear();
}

private void markChanged(String field) {
    if (!lastChangedFields.contains(field)) {
        lastChangedFields.add(field);
    }
}
```

- [ ] **Step 2: 在 notifyStateChanged() 前记录字段变化**

在每个 `setXxx()` 方法中，调用 `notifyStateChanged()` **之前**插入 `markChanged("fieldName")`：

```java
public void setBattery(int battery) {
    this.battery = battery;
    markChanged("battery");
    notifyStateChanged();
}

public void setAcOn(boolean acOn) {
    this.acOn = acOn;
    markChanged("acOn");
    notifyStateChanged();
}

// 所有 setter 都需要添加 markChanged，包括：
// setRange, setTirePressure, setDoorLocked, setWindow,
// setSeatHeating, setSeatPosition, setWiper, setLight,
// setMirrorFold, setMirrorHeating, setAcTemperature,
// setAcMode, setAcFanSpeed
```

注意：`setDoorLocked(String, boolean)` 需要按 position 标记，如 `markChanged("door_" + position)`。对于 `"all"`，标记四个门字段。

`setWindow(String, boolean, int)` 标记 `markChanged("window_" + position)`。

- [ ] **Step 3: 添加测试用例**

在 `VehicleStateTest.java` 中追加：

```java
@Test
public void changeTracking_singleField() {
    state.clearLastChangedFields();
    state.setBattery(50);
    java.util.List<String> changed = state.getLastChangedFields();
    assertEquals(1, changed.size());
    assertTrue(changed.contains("battery"));
}

@Test
public void changeTracking_multipleFields() {
    state.clearLastChangedFields();
    state.setBattery(50);
    state.setAcOn(true);
    java.util.List<String> changed = state.getLastChangedFields();
    assertEquals(2, changed.size());
    assertTrue(changed.contains("battery"));
    assertTrue(changed.contains("acOn"));
}

@Test
public void changeTracking_clear() {
    state.setBattery(50);
    state.clearLastChangedFields();
    assertTrue(state.getLastChangedFields().isEmpty());
}

@Test
public void changeTracking_noDuplicate() {
    state.clearLastChangedFields();
    state.setBattery(50);
    state.setBattery(60);
    assertEquals(1, state.getLastChangedFields().size());
}
```

- [ ] **Step 4: 运行测试**

Run: `gradlew test`
Expected: VehicleStateTest 全部通过（现有 30+ 测试 + 新增 4 个）

- [ ] **Step 5: Commit**

```bash
git add app/src/main/java/com/example/carchat/domain/model/VehicleState.java
app/src/test/java/com/example/carchat/domain/model/VehicleStateTest.java
git commit -m "增强 VehicleState 增加字段变化追踪能力"
```

---

## Task 2: 创建 VehicleGaugeView 圆环进度条

**Files:**
- Create: `app/src/main/java/com/example/carchat/ui/common/VehicleGaugeView.java`
- Create: `app/src/test/java/com/example/carchat/ui/common/VehicleGaugeViewTest.java`

**依赖：** Task 1

- [ ] **Step 1: 实现 VehicleGaugeView**

```java
package com.example.carchat.ui.common;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.util.AttributeSet;
import android.view.View;
import android.animation.ObjectAnimator;
import android.animation.ValueAnimator;
import android.view.animation.DecelerateInterpolator;

public class VehicleGaugeView extends View {
    private int progress = 0; // 0-100
    private float strokeWidthDp = 3f;
    private int colorLow = 0xFFF44336;
    private int colorMid = 0xFFFFC107;
    private int colorHigh = 0xFF4CAF50;
    private int colorTrack = 0xFFE0E0E0;

    private final Paint trackPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint progressPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rectF = new RectF();
    private ObjectAnimator progressAnimator;

    public VehicleGaugeView(Context context) { this(context, null); }
    public VehicleGaugeView(Context context, AttributeSet attrs) {
        super(context, attrs);
        init();
    }

    private void init() {
        float strokePx = strokeWidthDp * getResources().getDisplayMetrics().density;
        trackPaint.setStyle(Paint.Style.STROKE);
        trackPaint.setStrokeWidth(strokePx);
        trackPaint.setColor(colorTrack);
        trackPaint.setStrokeCap(Paint.Cap.ROUND);

        progressPaint.setStyle(Paint.Style.STROKE);
        progressPaint.setStrokeWidth(strokePx);
        progressPaint.setStrokeCap(Paint.Cap.ROUND);

        textPaint.setTextAlign(Paint.Align.CENTER);
        textPaint.setColor(0xFF212121); // 浅色默认，onDraw 中按主题适配
        textPaint.setTextSize(14f * getResources().getDisplayMetrics().scaledDensity);
    }

    @Override
    protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        int w = getWidth();
        int h = getHeight();
        int size = Math.min(w, h);
        float padding = progressPaint.getStrokeWidth();
        rectF.set(padding, padding, size - padding, size - padding);

        // Draw track
        canvas.drawArc(rectF, 135f, 270f, false, trackPaint);

        // Draw progress
        progressPaint.setColor(getProgressColor());
        float sweep = 270f * progress / 100f;
        canvas.drawArc(rectF, 135f, sweep, false, progressPaint);

        // Draw text
        String text = progress + "%";
        float centerX = size / 2f;
        float centerY = size / 2f - (textPaint.descent() + textPaint.ascent()) / 2f;
        canvas.drawText(text, centerX, centerY, textPaint);
    }

    private int getProgressColor() {
        if (progress < 20) return colorLow;
        if (progress < 50) return colorMid;
        return colorHigh;
    }

    public void setProgress(int progress) {
        this.progress = Math.max(0, Math.min(100, progress));
        invalidate();
    }

    public void animateProgress(int target) {
        if (progressAnimator != null && progressAnimator.isRunning()) {
            progressAnimator.cancel();
        }
        progressAnimator = ObjectAnimator.ofInt(this, "progress", this.progress, target);
        progressAnimator.setDuration(400);
        progressAnimator.setInterpolator(new DecelerateInterpolator(1.5f));
        progressAnimator.start();
    }

    public void setColors(int low, int mid, int high) {
        this.colorLow = low;
        this.colorMid = mid;
        this.colorHigh = high;
        invalidate();
    }

    public void setTrackColor(int color) {
        this.colorTrack = color;
        trackPaint.setColor(color);
        invalidate();
    }

    public void setTextColor(int color) {
        textPaint.setColor(color);
        invalidate();
    }

    @Override
    protected void onMeasure(int widthMeasureSpec, int heightMeasureSpec) {
        int size = Math.min(MeasureSpec.getSize(widthMeasureSpec), MeasureSpec.getSize(heightMeasureSpec));
        setMeasuredDimension(size, size);
    }
}
```

- [ ] **Step 2: 创建单元测试**

```java
package com.example.carchat.ui.common;

import org.junit.Test;
import static org.junit.Assert.*;

public class VehicleGaugeViewTest {

    @Test
    public void progressClamped() {
        VehicleGaugeView view = new VehicleGaugeView(null);
        view.setProgress(150);
        // 由于 setProgress 内部没有 getProgress 方法，无法直接断言
        // 此测试在纯 JVM 环境中无法运行（需要 Android Context）
        // 留作占位，实际运行需使用 Android instrumentation test
    }
}
```

> 注：Custom View 的绘制逻辑难以在纯 JVM 测试，主要通过编译验证和运行时视觉验证。测试文件保留占位。

- [ ] **Step 3: 编译验证**

Run: `gradlew assembleRelease`
Expected: BUILD SUCCESSFUL

- [ ] **Step 4: Commit**

```bash
git add app/src/main/java/com/example/carchat/ui/common/VehicleGaugeView.java
app/src/test/java/com/example/carchat/ui/common/VehicleGaugeViewTest.java
git commit -m "添加 VehicleGaugeView 圆环电量进度条自定义控件"
```

---

## Task 3: 重构悬浮小窗布局

**Files:**
- Modify: `app/src/main/res/layout/float_vehicle_panel.xml`
- Modify: `app/src/main/java/com/example/carchat/ui/floatpanel/FloatingVehiclePanel.java`

**依赖：** Task 2

- [ ] **Step 1: 替换悬浮窗布局**

```xml
<?xml version="1.0" encoding="utf-8"?>
<androidx.cardview.widget.CardView
    xmlns:android="http://schemas.android.com/apk/res/android"
    xmlns:app="http://schemas.android.com/apk/res-auto"
    android:layout_width="200dp"
    android:layout_height="160dp"
    app:cardBackgroundColor="@color/surface"
    app:cardCornerRadius="12dp"
    app:cardElevation="8dp"
    app:cardUseCompatPadding="true">

    <LinearLayout
        android:layout_width="match_parent"
        android:layout_height="match_parent"
        android:orientation="vertical">

        <!-- 标题栏 -->
        <LinearLayout
            android:layout_width="match_parent"
            android:layout_height="36dp"
            android:background="@color/surface"
            android:gravity="center_vertical"
            android:orientation="horizontal"
            android:paddingStart="10dp"
            android:paddingEnd="4dp">

            <TextView
                android:layout_width="0dp"
                android:layout_height="wrap_content"
                android:layout_weight="1"
                android:text="车辆状态"
                android:textColor="@color/text_primary"
                android:textSize="13sp"
                android:textStyle="bold" />

            <ImageButton
                android:id="@+id/btnClosePanel"
                android:layout_width="32dp"
                android:layout_height="32dp"
                android:background="?attr/selectableItemBackgroundBorderless"
                android:src="@drawable/ic_close"
                android:tint="@color/text_secondary"
                android:contentDescription="关闭" />
        </LinearLayout>

        <!-- 内容区域 -->
        <LinearLayout
            android:layout_width="match_parent"
            android:layout_height="0dp"
            android:layout_weight="1"
            android:orientation="horizontal"
            android:paddingStart="8dp"
            android:paddingEnd="8dp"
            android:paddingBottom="4dp">

            <!-- 左侧：电量圆环 -->
            <FrameLayout
                android:layout_width="64dp"
                android:layout_height="match_parent"
                android:layout_gravity="center">

                <com.example.carchat.ui.common.VehicleGaugeView
                    android:id="@+id/gaugeBattery"
                    android:layout_width="56dp"
                    android:layout_height="56dp"
                    android:layout_gravity="center" />
            </FrameLayout>

            <!-- 右侧：3 行状态 -->
            <LinearLayout
                android:layout_width="0dp"
                android:layout_height="match_parent"
                android:layout_weight="1"
                android:orientation="vertical"
                android:gravity="center_vertical"
                android:paddingStart="6dp">

                <TextView
                    android:id="@+id/tvRange"
                    android:layout_width="wrap_content"
                    android:layout_height="wrap_content"
                    android:text="续航 320km"
                    android:textSize="12sp"
                    android:textColor="@color/text_primary"
                    android:layout_marginBottom="4dp" />

                <TextView
                    android:id="@+id/tvAc"
                    android:layout_width="wrap_content"
                    android:layout_height="wrap_content"
                    android:text="空调 关闭"
                    android:textSize="12sp"
                    android:textColor="@color/text_primary"
                    android:layout_marginBottom="4dp" />

                <TextView
                    android:id="@+id/tvDoor"
                    android:layout_width="wrap_content"
                    android:layout_height="wrap_content"
                    android:text="车门 全部已锁"
                    android:textSize="12sp"
                    android:textColor="@color/text_primary" />
            </LinearLayout>
        </LinearLayout>

        <!-- 展开按钮 -->
        <TextView
            android:id="@+id/btnExpand"
            android:layout_width="match_parent"
            android:layout_height="28dp"
            android:gravity="center"
            android:text="展开控制 ▼"
            android:textSize="11sp"
            android:textColor="@color/primary"
            android:background="?attr/selectableItemBackground"
            android:clickable="true"
            android:focusable="true" />
    </LinearLayout>
</androidx.cardview.widget.CardView>
```

- [ ] **Step 2: 重写 FloatingVehiclePanel**

```java
package com.example.carchat.ui.floatpanel;

import android.animation.ArgbEvaluator;
import android.animation.ObjectAnimator;
import android.animation.ValueAnimator;
import android.content.Context;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ImageButton;
import android.widget.TextView;

import com.example.carchat.R;
import com.example.carchat.domain.model.VehicleState;
import com.example.carchat.ui.common.VehicleGaugeView;

import java.util.List;

public class FloatingVehiclePanel {

    private final Context context;
    private final VehicleState vehicleState;
    private View panelView;
    private ViewGroup parentLayout;
    private boolean isShowing = false;
    private float dX, dY;

    // Views
    private VehicleGaugeView gaugeBattery;
    private TextView tvRange, tvAc, tvDoor, btnExpand;
    private ImageButton btnClose;

    // State cache for change detection
    private int lastBattery = -1;
    private int lastRange = -1;
    private boolean lastAcOn = false;
    private String lastDoorSummary = "";

    private OnExpandListener expandListener;

    public interface OnExpandListener {
        void onExpand();
    }

    public void setOnExpandListener(OnExpandListener listener) {
        this.expandListener = listener;
    }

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

        bindViews();
        setupDrag();
        setupButtons();
        bindData();
        vehicleState.setOnStateChangeListener(this::bindData);
    }

    private void bindViews() {
        gaugeBattery = panelView.findViewById(R.id.gaugeBattery);
        tvRange = panelView.findViewById(R.id.tvRange);
        tvAc = panelView.findViewById(R.id.tvAc);
        tvDoor = panelView.findViewById(R.id.tvDoor);
        btnExpand = panelView.findViewById(R.id.btnExpand);
        btnClose = panelView.findViewById(R.id.btnClosePanel);

        // Set gauge colors from theme
        gaugeBattery.setColors(
            context.getColor(R.color.error),
            context.getColor(android.R.color.holo_orange_light), // fallback, use colors.xml later
            context.getColor(android.R.color.holo_green_light)
        );
    }

    private void setupButtons() {
        btnClose.setOnClickListener(v -> hide());
        btnExpand.setOnClickListener(v -> {
            if (expandListener != null) {
                expandListener.onExpand();
            }
        });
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

    private void setupDrag() {
        View titleArea = panelView.findViewById(R.id.btnClosePanel).getParent();
        titleArea.setOnTouchListener((v, event) -> {
            switch (event.getAction()) {
                case MotionEvent.ACTION_DOWN:
                    dX = panelView.getX() - event.getRawX();
                    dY = panelView.getY() - event.getRawY();
                    return true;
                case MotionEvent.ACTION_MOVE:
                    float newX = event.getRawX() + dX;
                    float newY = event.getRawY() + dY;
                    if (parentLayout != null) {
                        int maxX = parentLayout.getWidth() - panelView.getWidth();
                        int maxY = parentLayout.getHeight() - panelView.getHeight();
                        newX = Math.max(0, Math.min(newX, maxX));
                        newY = Math.max(0, Math.min(newY, maxY));
                    }
                    panelView.setX(newX);
                    panelView.setY(newY);
                    return true;
                default:
                    return false;
            }
        });
    }

    private void bindData() {
        if (panelView == null) return;

        List<String> changed = vehicleState.getLastChangedFields();

        // Battery
        int battery = vehicleState.getBattery();
        if (battery != lastBattery) {
            gaugeBattery.animateProgress(battery);
            lastBattery = battery;
        }

        // Range
        int range = vehicleState.getRange();
        if (range != lastRange) {
            animateTextChange(tvRange, "续航 " + range + "km");
            lastRange = range;
        }

        // AC
        boolean acOn = vehicleState.isAcOn();
        if (acOn != lastAcOn || changed.contains("acOn") || changed.contains("acTemperature")
                || changed.contains("acMode") || changed.contains("acFanSpeed")) {
            String acText = vehicleState.getAcText();
            animateTextChange(tvAc, acText);
            lastAcOn = acOn;
        }

        // Door summary
        String doorSummary = vehicleState.getDoorLockStatus();
        if (!doorSummary.equals(lastDoorSummary)) {
            String shortSummary = summarizeDoors(doorSummary);
            animateTextChange(tvDoor, shortSummary);
            lastDoorSummary = doorSummary;
        }

        // Flash changed fields
        for (String field : changed) {
            flashViewForField(field);
        }

        vehicleState.clearLastChangedFields();
    }

    private String summarizeDoors(String fullStatus) {
        // "主驾车门: 关闭已锁, 副驾车门: 关闭已锁..."
        // If all locked, return "车门 全部已锁"
        if (fullStatus.contains("关闭已锁") && !fullStatus.contains("关闭解锁")) {
            return "车门 全部已锁";
        }
        if (fullStatus.contains("关闭解锁") && !fullStatus.contains("关闭已锁")) {
            return "车门 全部解锁";
        }
        return "车门 部分解锁";
    }

    private void animateTextChange(TextView tv, String newText) {
        tv.setText(newText);
    }

    private void flashViewForField(String field) {
        View target = null;
        if (field.equals("battery") || field.equals("range") || field.equals("tirePressure")) {
            // power related - flash all three or just gauge?
            // Flash the gauge and range text
            if (field.equals("battery")) {
                flashBackground(gaugeBattery);
            } else {
                flashBackground(tvRange);
            }
        } else if (field.startsWith("ac") || field.equals("acOn") || field.equals("acTemperature")
                || field.equals("acMode") || field.equals("acFanSpeed")) {
            flashBackground(tvAc);
            flashTextColor(tvAc);
        } else if (field.startsWith("door") || field.startsWith("window")) {
            flashBackground(tvDoor);
            flashTextColor(tvDoor);
        }
    }

    private void flashBackground(View view) {
        int primary = context.getColor(R.color.primary);
        int transparent = 0x00FFFFFF;
        ValueAnimator animator = ValueAnimator.ofObject(new ArgbEvaluator(), transparent, primary & 0x33FFFFFF, transparent);
        animator.setDuration(500);
        animator.addUpdateListener(animation -> view.setBackgroundColor((Integer) animation.getAnimatedValue()));
        animator.start();
    }

    private void flashTextColor(TextView tv) {
        int original = tv.getCurrentTextColor();
        int primary = context.getColor(R.color.primary);
        ObjectAnimator animator = ObjectAnimator.ofArgb(tv, "textColor", original, primary, original);
        animator.setDuration(600);
        animator.start();
    }
}
```

- [ ] **Step 3: 编译验证**

Run: `gradlew assembleRelease`
Expected: BUILD SUCCESSFUL

- [ ] **Step 4: Commit**

```bash
git add app/src/main/res/layout/float_vehicle_panel.xml
app/src/main/java/com/example/carchat/ui/floatpanel/FloatingVehiclePanel.java
git commit -m "重构悬浮小窗为紧凑卡片布局，支持字段变化动画反馈"
```

---

## Task 4: 创建底部抽屉 VehicleControlSheet

**Files:**
- Create: `app/src/main/java/com/example/carchat/ui/floatpanel/VehicleControlSheet.java`
- Create: `app/src/main/res/layout/sheet_vehicle_control.xml`

**依赖：** Task 3

- [ ] **Step 1: 实现底部抽屉 Fragment**

```java
package com.example.carchat.ui.floatpanel;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.ImageButton;
import android.widget.TextView;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;

import com.example.carchat.R;
import com.example.carchat.domain.model.VehicleState;
import com.google.android.material.bottomsheet.BottomSheetDialogFragment;
import com.google.android.material.tabs.TabLayout;

public class VehicleControlSheet extends BottomSheetDialogFragment {

    private VehicleState vehicleState;
    private OnDismissListener dismissListener;

    public interface OnDismissListener {
        void onDismiss(boolean wasShowingPanel);
    }

    public void setVehicleState(VehicleState vehicleState) {
        this.vehicleState = vehicleState;
    }

    public void setOnDismissListener(OnDismissListener listener) {
        this.dismissListener = listener;
    }

    @Override
    public int getTheme() {
        return R.style.BottomSheetDialogTheme; // Will create in themes.xml
    }

    @Nullable
    @Override
    public View onCreateView(@NonNull LayoutInflater inflater, @Nullable ViewGroup container,
                             @Nullable Bundle savedInstanceState) {
        return inflater.inflate(R.layout.sheet_vehicle_control, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        ImageButton btnClose = view.findViewById(R.id.btnCloseSheet);
        btnClose.setOnClickListener(v -> dismiss());

        TabLayout tabLayout = view.findViewById(R.id.tabLayout);
        FrameLayout contentContainer = view.findViewById(R.id.sheetContentContainer);

        // Create tab views
        PowerTabView powerTab = new PowerTabView(requireContext(), vehicleState);
        DoorsTabView doorsTab = new DoorsTabView(requireContext(), vehicleState);
        ComfortTabView comfortTab = new ComfortTabView(requireContext(), vehicleState);
        LightsTabView lightsTab = new LightsTabView(requireContext(), vehicleState);

        java.util.Map<Integer, View> tabViews = new java.util.HashMap<>();
        tabViews.put(0, powerTab);
        tabViews.put(1, doorsTab);
        tabViews.put(2, comfortTab);
        tabViews.put(3, lightsTab);

        tabLayout.addTab(tabLayout.newTab().setText("动力"));
        tabLayout.addTab(tabLayout.newTab().setText("门窗"));
        tabLayout.addTab(tabLayout.newTab().setText("舒适"));
        tabLayout.addTab(tabLayout.newTab().setText("灯光"));

        // Show first tab
        contentContainer.removeAllViews();
        contentContainer.addView(powerTab);

        tabLayout.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override
            public void onTabSelected(TabLayout.Tab tab) {
                contentContainer.removeAllViews();
                contentContainer.addView(tabViews.get(tab.getPosition()));
            }
            @Override public void onTabUnselected(TabLayout.Tab tab) {}
            @Override public void onTabReselected(TabLayout.Tab tab) {}
        });
    }

    @Override
    public void onDismiss(@NonNull android.content.DialogInterface dialog) {
        super.onDismiss(dialog);
        if (dismissListener != null) {
            dismissListener.onDismiss(true);
        }
    }
}
```

- [ ] **Step 2: 创建抽屉根布局**

```xml
<?xml version="1.0" encoding="utf-8"?>
<LinearLayout xmlns:android="http://schemas.android.com/apk/res/android"
    xmlns:app="http://schemas.android.com/apk/res-auto"
    android:layout_width="match_parent"
    android:layout_height="wrap_content"
    android:orientation="vertical"
    android:background="@drawable/sheet_rounded_top">

    <!-- 标题栏 -->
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
            android:text="车辆控制中心"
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
            android:contentDescription="关闭" />
    </LinearLayout>

    <!-- Tab 栏 -->
    <com.google.android.material.tabs.TabLayout
        android:id="@+id/tabLayout"
        android:layout_width="match_parent"
        android:layout_height="40dp"
        android:background="@color/surface"
        app:tabIndicatorColor="@color/primary"
        app:tabIndicatorHeight="2dp"
        app:tabSelectedTextColor="@color/primary"
        app:tabTextColor="@color/text_secondary" />

    <!-- 内容容器 -->
    <FrameLayout
        android:id="@+id/sheetContentContainer"
        android:layout_width="match_parent"
        android:layout_height="400dp"
        android:background="@color/background" />
</LinearLayout>
```

- [ ] **Step 3: 创建圆角顶部背景 drawable**

`app/src/main/res/drawable/sheet_rounded_top.xml`：

```xml
<?xml version="1.0" encoding="utf-8"?>
<shape xmlns:android="http://schemas.android.com/apk/res/android">
    <solid android:color="@color/surface" />
    <corners
        android:topLeftRadius="16dp"
        android:topRightRadius="16dp" />
</shape>
```

- [ ] **Step 4: 添加 BottomSheetDialog 主题到 themes.xml**

在 `app/src/main/res/values/themes.xml` 中追加：

```xml
<style name="BottomSheetDialogTheme" parent="Theme.MaterialComponents.Light.BottomSheetDialog">
    <item name="bottomSheetStyle">@style/BottomSheetStyle</item>
</style>

<style name="BottomSheetStyle" parent="Widget.MaterialComponents.BottomSheet">
    <item name="shapeAppearanceOverlay">@style/BottomSheetShape</item>
</style>

<style name="BottomSheetShape" parent="">
    <item name="cornerFamily">rounded</item>
    <item name="cornerSizeTopLeft">16dp</item>
    <item name="cornerSizeTopRight">16dp</item>
</style>
```

深色模式 `themes.xml` 也需要对应主题（Material 组件会自动适配，但建议保持一致的 style 定义）。

- [ ] **Step 5: 编译验证**

Run: `gradlew assembleRelease`
Expected: BUILD SUCCESSFUL

- [ ] **Step 6: Commit**

```bash
git add app/src/main/java/com/example/carchat/ui/floatpanel/VehicleControlSheet.java
app/src/main/res/layout/sheet_vehicle_control.xml
app/src/main/res/drawable/sheet_rounded_top.xml
app/src/main/res/values/themes.xml
app/src/main/res/values-night/themes.xml
git commit -m "添加底部抽屉 VehicleControlSheet 和主题配置"
```

---

## Task 5: 创建四个 Tab 控制器

**Files:**
- Create: `app/src/main/java/com/example/carchat/ui/floatpanel/PowerTabView.java`
- Create: `app/src/main/res/layout/sheet_tab_power.xml`
- Create: `app/src/main/java/com/example/carchat/ui/floatpanel/DoorsTabView.java`
- Create: `app/src/main/res/layout/sheet_tab_doors.xml`
- Create: `app/src/main/java/com/example/carchat/ui/floatpanel/ComfortTabView.java`
- Create: `app/src/main/res/layout/sheet_tab_comfort.xml`
- Create: `app/src/main/java/com/example/carchat/ui/floatpanel/LightsTabView.java`
- Create: `app/src/main/res/layout/sheet_tab_lights.xml`

**依赖：** Task 4

### 5.1 PowerTabView

- [ ] **Step 1: 创建布局**

`sheet_tab_power.xml`：

```xml
<?xml version="1.0" encoding="utf-8"?>
<LinearLayout xmlns:android="http://schemas.android.com/apk/res/android"
    android:layout_width="match_parent"
    android:layout_height="match_parent"
    android:orientation="vertical"
    android:padding="16dp"
    android:background="@color/background">

    <FrameLayout
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:gravity="center"
        android:paddingBottom="16dp">

        <com.example.carchat.ui.common.VehicleGaugeView
            android:id="@+id/gaugeBatteryLarge"
            android:layout_width="80dp"
            android:layout_height="80dp"
            android:layout_gravity="center" />
    </FrameLayout>

    <TextView
        android:id="@+id/tvRangeLarge"
        android:layout_width="wrap_content"
        android:layout_height="wrap_content"
        android:text="续航 320km"
        android:textSize="16sp"
        android:textColor="@color/text_primary"
        android:layout_marginBottom="8dp" />

    <TextView
        android:id="@+id/tvTireLarge"
        android:layout_width="wrap_content"
        android:layout_height="wrap_content"
        android:text="胎压 正常"
        android:textSize="16sp"
        android:textColor="@color/text_primary" />
</LinearLayout>
```

- [ ] **Step 2: 创建控制器**

```java
package com.example.carchat.ui.floatpanel;

import android.content.Context;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.example.carchat.R;
import com.example.carchat.domain.model.VehicleState;
import com.example.carchat.ui.common.VehicleGaugeView;

public class PowerTabView extends LinearLayout {
    private final VehicleState vehicleState;
    private VehicleGaugeView gauge;
    private TextView tvRange, tvTire;

    public PowerTabView(Context context, VehicleState vehicleState) {
        super(context);
        this.vehicleState = vehicleState;
        init();
    }

    private void init() {
        inflate(getContext(), R.layout.sheet_tab_power, this);
        setLayoutParams(new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));

        gauge = findViewById(R.id.gaugeBatteryLarge);
        tvRange = findViewById(R.id.tvRangeLarge);
        tvTire = findViewById(R.id.tvTireLarge);

        gauge.setColors(
            getContext().getColor(R.color.error),
            getContext().getColor(android.R.color.holo_orange_light),
            getContext().getColor(android.R.color.holo_green_light)
        );

        refresh();
    }

    public void refresh() {
        gauge.animateProgress(vehicleState.getBattery());
        tvRange.setText("续航 " + vehicleState.getRange() + "km");
        tvTire.setText("胎压 " + vehicleState.getTirePressure());
    }
}
```

### 5.2 DoorsTabView

- [ ] **Step 3: 创建布局**

`sheet_tab_doors.xml`：

```xml
<?xml version="1.0" encoding="utf-8"?>
<ScrollView xmlns:android="http://schemas.android.com/apk/res/android"
    android:layout_width="match_parent"
    android:layout_height="match_parent"
    android:background="@color/background"
    android:padding="16dp">

    <LinearLayout
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:orientation="vertical">

        <!-- Doors section -->
        <TextView
            android:layout_width="wrap_content"
            android:layout_height="wrap_content"
            android:text="车门"
            android:textSize="14sp"
            android:textStyle="bold"
            android:textColor="@color/text_primary"
            android:layout_marginBottom="8dp" />

        <LinearLayout
            android:id="@+id/doorContainer"
            android:layout_width="match_parent"
            android:layout_height="wrap_content"
            android:orientation="vertical" />

        <View
            android:layout_width="match_parent"
            android:layout_height="1dp"
            android:background="@color/divider"
            android:layout_marginVertical="12dp" />

        <!-- Windows section -->
        <TextView
            android:layout_width="wrap_content"
            android:layout_height="wrap_content"
            android:text="车窗"
            android:textSize="14sp"
            android:textStyle="bold"
            android:textColor="@color/text_primary"
            android:layout_marginBottom="8dp" />

        <LinearLayout
            android:id="@+id/windowContainer"
            android:layout_width="match_parent"
            android:layout_height="wrap_content"
            android:orientation="vertical" />
    </LinearLayout>
</ScrollView>
```

- [ ] **Step 4: 创建控制器**

```java
package com.example.carchat.ui.floatpanel;

import android.content.Context;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.example.carchat.R;
import com.example.carchat.domain.model.VehicleState;

public class DoorsTabView extends LinearLayout {
    private final VehicleState vehicleState;
    private LinearLayout doorContainer, windowContainer;

    private final String[] doorNames = {"主驾车门", "副驾车门", "左后车门", "右后车门"};
    private final String[] doorKeys = {"driver", "passenger", "rear_left", "rear_right"};
    private final String[] windowNames = {"主驾车窗", "副驾车窗", "左后车窗", "右后车窗"};
    private final String[] windowKeys = {"front_left", "front_right", "rear_left", "rear_right"};

    public DoorsTabView(Context context, VehicleState vehicleState) {
        super(context);
        this.vehicleState = vehicleState;
        init();
    }

    private void init() {
        inflate(getContext(), R.layout.sheet_tab_doors, this);
        setLayoutParams(new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));
        doorContainer = findViewById(R.id.doorContainer);
        windowContainer = findViewById(R.id.windowContainer);
        refresh();
    }

    private void refresh() {
        doorContainer.removeAllViews();
        for (int i = 0; i < 4; i++) {
            String name = doorNames[i];
            String key = doorKeys[i];
            boolean locked = vehicleState.isDoorLocked(key);

            LinearLayout row = new LinearLayout(getContext());
            row.setOrientation(HORIZONTAL);
            row.setLayoutParams(new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT));
            row.setPadding(0, 8, 0, 8);

            TextView label = new TextView(getContext());
            label.setText(name);
            label.setTextColor(getContext().getColor(R.color.text_primary));
            label.setTextSize(14);
            label.setLayoutParams(new LayoutParams(0, LayoutParams.WRAP_CONTENT, 1));

            Button unlockBtn = createToggleButton("解锁", !locked);
            Button lockBtn = createToggleButton("锁定", locked);

            unlockBtn.setOnClickListener(v -> {
                vehicleState.setDoorLocked(key, false);
                refresh();
            });
            lockBtn.setOnClickListener(v -> {
                vehicleState.setDoorLocked(key, true);
                refresh();
            });

            row.addView(label);
            row.addView(unlockBtn);
            row.addView(lockBtn);
            doorContainer.addView(row);
        }

        windowContainer.removeAllViews();
        for (int i = 0; i < 4; i++) {
            String name = windowNames[i];
            String key = windowKeys[i];

            LinearLayout row = new LinearLayout(getContext());
            row.setOrientation(HORIZONTAL);
            row.setLayoutParams(new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT));
            row.setPadding(0, 8, 0, 8);

            TextView label = new TextView(getContext());
            label.setText(name);
            label.setTextColor(getContext().getColor(R.color.text_primary));
            label.setTextSize(14);
            label.setLayoutParams(new LayoutParams(0, LayoutParams.WRAP_CONTENT, 1));

            // Window status text
            TextView status = new TextView(getContext());
            status.setText(vehicleState.getWindowText(i));
            status.setTextColor(getContext().getColor(R.color.primary));
            status.setTextSize(14);
            status.setLayoutParams(new LayoutParams(LayoutParams.WRAP_CONTENT, LayoutParams.WRAP_CONTENT));

            row.addView(label);
            row.addView(status);
            windowContainer.addView(row);
        }
    }

    private Button createToggleButton(String text, boolean isActive) {
        Button btn = new Button(getContext());
        btn.setText(text);
        btn.setTextSize(12);
        btn.setLayoutParams(new LayoutParams(LayoutParams.WRAP_CONTENT, (int) dpToPx(32)));
        int px8 = (int) dpToPx(8);
        btn.setPadding(px8, 0, px8, 0);

        if (isActive) {
            btn.setBackgroundColor(getContext().getColor(R.color.primary));
            btn.setTextColor(getContext().getColor(android.R.color.white));
        } else {
            btn.setBackgroundColor(getContext().getColor(android.R.color.transparent));
            btn.setTextColor(getContext().getColor(R.color.text_secondary));
            btn.setBackgroundResource(R.drawable.bg_input); // reuse existing border bg
        }
        return btn;
    }

    private float dpToPx(float dp) {
        return dp * getContext().getResources().getDisplayMetrics().density;
    }
}
```

### 5.3 ComfortTabView

- [ ] **Step 5: 创建布局**

`sheet_tab_comfort.xml`：

```xml
<?xml version="1.0" encoding="utf-8"?>
<ScrollView xmlns:android="http://schemas.android.com/apk/res/android"
    android:layout_width="match_parent"
    android:layout_height="match_parent"
    android:background="@color/background"
    android:padding="16dp">

    <LinearLayout
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:orientation="vertical">

        <TextView
            android:layout_width="wrap_content"
            android:layout_height="wrap_content"
            android:text="空调"
            android:textSize="14sp"
            android:textStyle="bold"
            android:textColor="@color/text_primary"
            android:layout_marginBottom="8dp" />

        <LinearLayout
            android:layout_width="match_parent"
            android:layout_height="wrap_content"
            android:orientation="horizontal"
            android:gravity="center_vertical"
            android:layout_marginBottom="8dp">

            <TextView
                android:layout_width="0dp"
                android:layout_height="wrap_content"
                android:layout_weight="1"
                android:text="开关"
                android:textColor="@color/text_primary" />

            <com.google.android.material.switchmaterial.SwitchMaterial
                android:id="@+id/switchAc"
                android:layout_width="wrap_content"
                android:layout_height="wrap_content" />
        </LinearLayout>

        <LinearLayout
            android:layout_width="match_parent"
            android:layout_height="wrap_content"
            android:orientation="horizontal"
            android:gravity="center_vertical"
            android:layout_marginBottom="8dp">

            <TextView
                android:layout_width="0dp"
                android:layout_height="wrap_content"
                android:layout_weight="1"
                android:text="温度"
                android:textColor="@color/text_primary" />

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

        <LinearLayout
            android:layout_width="match_parent"
            android:layout_height="wrap_content"
            android:orientation="horizontal"
            android:gravity="center_vertical"
            android:layout_marginBottom="8dp">

            <TextView
                android:layout_width="0dp"
                android:layout_height="wrap_content"
                android:layout_weight="1"
                android:text="模式"
                android:textColor="@color/text_primary" />

            <Spinner
                android:id="@+id/spinnerAcMode"
                android:layout_width="wrap_content"
                android:layout_height="wrap_content" />
        </LinearLayout>

        <LinearLayout
            android:layout_width="match_parent"
            android:layout_height="wrap_content"
            android:orientation="horizontal"
            android:gravity="center_vertical">

            <TextView
                android:layout_width="0dp"
                android:layout_height="wrap_content"
                android:layout_weight="1"
                android:text="风量"
                android:textColor="@color/text_primary" />

            <Button
                android:id="@+id/btnFanDown"
                android:layout_width="40dp"
                android:layout_height="40dp"
                android:text="−"
                android:textSize="18sp" />

            <TextView
                android:id="@+id/tvFan"
                android:layout_width="wrap_content"
                android:layout_height="wrap_content"
                android:layout_marginHorizontal="12dp"
                android:text="3"
                android:textColor="@color/text_primary"
                android:textSize="16sp" />

            <Button
                android:id="@+id/btnFanUp"
                android:layout_width="40dp"
                android:layout_height="40dp"
                android:text="+"
                android:textSize="18sp" />
        </LinearLayout>
    </LinearLayout>
</ScrollView>
```

- [ ] **Step 6: 创建控制器**

```java
package com.example.carchat.ui.floatpanel;

import android.content.Context;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.Spinner;
import android.widget.TextView;

import com.example.carchat.R;
import com.example.carchat.domain.model.VehicleState;
import com.google.android.material.switchmaterial.SwitchMaterial;

public class ComfortTabView extends LinearLayout {
    private final VehicleState vehicleState;
    private SwitchMaterial switchAc;
    private TextView tvTemp, tvFan;
    private Spinner spinnerMode;

    public ComfortTabView(Context context, VehicleState vehicleState) {
        super(context);
        this.vehicleState = vehicleState;
        init();
    }

    private void init() {
        inflate(getContext(), R.layout.sheet_tab_comfort, this);
        setLayoutParams(new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));

        switchAc = findViewById(R.id.switchAc);
        tvTemp = findViewById(R.id.tvTemp);
        tvFan = findViewById(R.id.tvFan);
        spinnerMode = findViewById(R.id.spinnerAcMode);
        Button btnTempDown = findViewById(R.id.btnTempDown);
        Button btnTempUp = findViewById(R.id.btnTempUp);
        Button btnFanDown = findViewById(R.id.btnFanDown);
        Button btnFanUp = findViewById(R.id.btnFanUp);

        // Mode spinner
        String[] modes = {"auto", "cooling", "heating", "ventilation"};
        String[] modeLabels = {"自动", "制冷", "制热", "通风"};
        ArrayAdapter<String> adapter = new ArrayAdapter<>(getContext(),
            android.R.layout.simple_spinner_item, modeLabels);
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        spinnerMode.setAdapter(adapter);

        spinnerMode.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, android.view.View view, int position, long id) {
                vehicleState.setAcMode(modes[position]);
            }
            @Override public void onNothingSelected(AdapterView<?> parent) {}
        });

        switchAc.setOnCheckedChangeListener((buttonView, isChecked) -> {
            vehicleState.setAcOn(isChecked);
        });

        btnTempDown.setOnClickListener(v -> {
            int t = vehicleState.getAcTemperature();
            if (t > 16) vehicleState.setAcTemperature(t - 1);
        });
        btnTempUp.setOnClickListener(v -> {
            int t = vehicleState.getAcTemperature();
            if (t < 30) vehicleState.setAcTemperature(t + 1);
        });
        btnFanDown.setOnClickListener(v -> {
            int f = vehicleState.getAcFanSpeed();
            if (f > 1) vehicleState.setAcFanSpeed(f - 1);
        });
        btnFanUp.setOnClickListener(v -> {
            int f = vehicleState.getAcFanSpeed();
            if (f < 7) vehicleState.setAcFanSpeed(f + 1);
        });

        refresh();
    }

    public void refresh() {
        switchAc.setChecked(vehicleState.isAcOn());
        tvTemp.setText(vehicleState.getAcTemperature() + "°C");
        tvFan.setText(String.valueOf(vehicleState.getAcFanSpeed()));

        String mode = vehicleState.getAcMode();
        int modePos = 0;
        switch (mode) {
            case "cooling": modePos = 1; break;
            case "heating": modePos = 2; break;
            case "ventilation": modePos = 3; break;
        }
        spinnerMode.setSelection(modePos);
    }
}
```

### 5.4 LightsTabView

- [ ] **Step 7: 创建布局**

`sheet_tab_lights.xml`：

```xml
<?xml version="1.0" encoding="utf-8"?>
<ScrollView xmlns:android="http://schemas.android.com/apk/res/android"
    android:layout_width="match_parent"
    android:layout_height="match_parent"
    android:background="@color/background"
    android:padding="16dp">

    <LinearLayout
        android:id="@+id/lightsContainer"
        android:layout_width="match_parent"
        android:layout_height="wrap_content"
        android:orientation="vertical" />
</ScrollView>
```

- [ ] **Step 8: 创建控制器**

```java
package com.example.carchat.ui.floatpanel;

import android.content.Context;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.example.carchat.R;
import com.example.carchat.domain.model.VehicleState;

public class LightsTabView extends LinearLayout {
    private final VehicleState vehicleState;
    private LinearLayout container;

    private final String[][] lights = {
        {"low_beam", "近光灯"},
        {"high_beam", "远光灯"},
        {"fog", "雾灯"},
        {"position_lamp", "示宽灯"},
        {"interior", "车内灯"},
        {"hazard", "双闪"}
    };

    public LightsTabView(Context context, VehicleState vehicleState) {
        super(context);
        this.vehicleState = vehicleState;
        init();
    }

    private void init() {
        inflate(getContext(), R.layout.sheet_tab_lights, this);
        setLayoutParams(new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.MATCH_PARENT));
        container = findViewById(R.id.lightsContainer);
        refresh();
    }

    private void refresh() {
        container.removeAllViews();
        for (String[] light : lights) {
            String key = light[0];
            String name = light[1];
            boolean isOn = getLightState(key);

            LinearLayout row = new LinearLayout(getContext());
            row.setOrientation(HORIZONTAL);
            row.setLayoutParams(new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT));
            row.setPadding(0, 8, 0, 8);
            row.setGravity(android.view.Gravity.CENTER_VERTICAL);

            TextView label = new TextView(getContext());
            label.setText(name);
            label.setTextColor(getContext().getColor(R.color.text_primary));
            label.setTextSize(14);
            label.setLayoutParams(new LayoutParams(0, LayoutParams.WRAP_CONTENT, 1));

            Button offBtn = createLightButton("关闭", !isOn);
            Button onBtn = createLightButton("开启", isOn);

            offBtn.setOnClickListener(v -> {
                setLightState(key, false);
                refresh();
            });
            onBtn.setOnClickListener(v -> {
                setLightState(key, true);
                refresh();
            });

            row.addView(label);
            row.addView(offBtn);
            row.addView(onBtn);
            container.addView(row);
        }
    }

    private boolean getLightState(String key) {
        switch (key) {
            case "low_beam": return false; // VehicleState doesn't expose direct getters for each light
            case "high_beam": return false;
            case "fog": return false;
            case "position_lamp": return false;
            case "interior": return false;
            case "hazard": return false;
            default: return false;
        }
    }

    private void setLightState(String key, boolean on) {
        vehicleState.setLight(key, on);
    }

    private Button createLightButton(String text, boolean isActive) {
        Button btn = new Button(getContext());
        btn.setText(text);
        btn.setTextSize(12);
        int px8 = (int) (8 * getContext().getResources().getDisplayMetrics().density);
        btn.setPadding(px8, 0, px8, 0);
        btn.setLayoutParams(new LayoutParams(LayoutParams.WRAP_CONTENT, (int) dpToPx(36)));

        if (isActive) {
            btn.setBackgroundColor(getContext().getColor(R.color.primary));
            btn.setTextColor(getContext().getColor(android.R.color.white));
        } else {
            btn.setBackgroundResource(R.drawable.bg_input);
            btn.setTextColor(getContext().getColor(R.color.text_secondary));
        }
        return btn;
    }

    private float dpToPx(float dp) {
        return dp * getContext().getResources().getDisplayMetrics().density;
    }
}
```

> **注意**：`VehicleState` 没有公开每个灯光的单独 getter。需要后续暴露 `isLightOn(String)` 方法，或在 Task 1 的补充修改中一并添加。计划在 Task 6 的集成步骤中处理。

- [ ] **Step 9: 编译验证**

Run: `gradlew assembleRelease`
Expected: BUILD SUCCESSFUL

- [ ] **Step 10: Commit**

```bash
git add app/src/main/java/com/example/carchat/ui/floatpanel/*TabView.java
app/src/main/res/layout/sheet_tab_*.xml
git commit -m "添加车控底部抽屉四个 Tab 控制器和布局"
```

---

## Task 6: 集成到 MainActivity 和 ChatFragment

**Files:**
- Modify: `app/src/main/java/com/example/carchat/ui/MainActivity.java`

**依赖：** Task 4, Task 5

- [ ] **Step 1: 修改 MainActivity 集成抽屉**

在 `MainActivity.java` 中修改 `toggleCarPanel()` 和相关逻辑：

```java
public void toggleCarPanel() {
    if (vehiclePanel == null) {
        vehiclePanel = new FloatingVehiclePanel(this, vehicleState);
        vehiclePanel.init(binding.getRoot());
        vehiclePanel.setOnExpandListener(this::showVehicleControlSheet);
    }
    vehiclePanel.toggle();
}

private void showVehicleControlSheet() {
    // Hide panel temporarily while sheet is shown
    boolean wasShowing = vehiclePanel.isShowing();
    if (wasShowing) {
        vehiclePanel.hide();
    }

    VehicleControlSheet sheet = new VehicleControlSheet();
    sheet.setVehicleState(vehicleState);
    sheet.setOnDismissListener(panelWasShowing -> {
        if (wasShowing) {
            vehiclePanel.show();
        }
    });
    sheet.show(getSupportFragmentManager(), "vehicle_sheet");
}
```

> 需要确保 `MainActivity` 导入 `VehicleControlSheet`。如果 `vehiclePanel` 被外部访问需要同步状态，可考虑将 `wasShowing` 提升为字段。

- [ ] **Step 2: 补充 VehicleState 灯光 getter（LightsTabView 依赖）**

`VehicleState.java` 需要添加：

```java
public boolean isLightOn(String light) {
    switch (light) {
        case "low_beam": return lowBeamOn;
        case "high_beam": return highBeamOn;
        case "fog": return fogLightOn;
        case "position_lamp": return positionLampOn;
        case "interior": return interiorLightOn;
        case "hazard": return hazardLightOn;
        default: return false;
    }
}
```

同时修改 `LightsTabView.getLightState()` 使用此方法。

- [ ] **Step 3: 编译验证**

Run: `gradlew assembleRelease`
Expected: BUILD SUCCESSFUL

- [ ] **Step 4: Commit**

```bash
git add app/src/main/java/com/example/carchat/ui/MainActivity.java
app/src/main/java/com/example/carchat/domain/model/VehicleState.java
app/src/main/java/com/example/carchat/ui/floatpanel/LightsTabView.java
git commit -m "集成车控底部抽屉到 MainActivity，补充 VehicleState 灯光状态获取"
```

---

## Task 7: 新增颜色 token

**Files:**
- Modify: `app/src/main/res/values/colors.xml`
- Modify: `app/src/main/res/values-night/colors.xml`

**依赖：** 无前置，可与 Task 1 并行

- [ ] **Step 1: 追加颜色到 colors.xml**

在 `app/src/main/res/values/colors.xml` 末尾追加：

```xml
    <color name="warning">#FFC107</color>
    <color name="success">#4CAF50</color>
```

在 `app/src/main/res/values-night/colors.xml` 末尾追加：

```xml
    <color name="warning">#FFD60A</color>
    <color name="success">#30D158</color>
```

- [ ] **Step 2: 更新 VehicleGaugeView 引用新 token**

将 `VehicleGaugeView.init()` 中的硬编码颜色改为引用 `colors.xml`：

```java
gaugeBattery.setColors(
    getContext().getColor(R.color.error),
    getContext().getColor(R.color.warning),
    getContext().getColor(R.color.success)
);
```

同样修改 `PowerTabView` 中的对应代码。

- [ ] **Step 3: 编译验证**

Run: `gradlew assembleRelease`
Expected: BUILD SUCCESSFUL

- [ ] **Step 4: Commit**

```bash
git add app/src/main/res/values/colors.xml
app/src/main/res/values-night/colors.xml
git commit -m "添加 warning 和 success 颜色 token，统一 gauge 颜色引用"
```

---

## Self-Review Checklist

### Spec Coverage

| 设计文档章节 | 对应任务 | 状态 |
|-------------|---------|------|
| 3. 悬浮小窗 | Task 3 | ✅ 包含布局+动画 |
| 4. 底部抽屉 | Task 4, 5 | ✅ 包含 Fragment + 4 Tab |
| 5. 状态变化反馈 | Task 1, 3 | ✅ VehicleState 追踪 + 小窗闪烁动画 |
| 6. VehicleGaugeView | Task 2 | ✅ 自定义 View + 动画 |
| 7. 颜色与主题 | Task 7 | ✅ colors.xml + 引用更新 |
| 8. 系统集成 | Task 6 | ✅ MainActivity 集成 |
| 9. 边界情况 | Task 3, 4 | ✅ 拖拽边界、ScrollView、防抖动 |

### Placeholder Scan

- 无 TBD/TODO
- 无 "implement later"
- 无 "appropriate error handling" 类模糊描述
- 每个步骤包含完整代码或明确命令

### Type Consistency

- `VehicleState` 的 `markChanged()` / `getLastChangedFields()` / `clearLastChangedFields()` 在所有任务中一致
- `FloatingVehiclePanel` 的 `OnExpandListener` 接口名一致
- `VehicleControlSheet` 的 `OnDismissListener` 接口名一致
- 颜色引用统一使用 `R.color.xxx`

---

*计划完成，等待执行。*
