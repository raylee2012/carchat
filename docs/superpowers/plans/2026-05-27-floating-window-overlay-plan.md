# 悬浮窗改为系统级 Overlay 实现计划

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 将车控悬浮窗从 Activity 内 View 改为独立 WindowManager 系统级 Overlay，后台仍可见，抽屉同步改造

**Architecture:** WindowOverlayService 持有 WindowManager，WindowOverlayManager 单例管理小窗+抽屉+遮罩三个 View 的状态机切换，FloatingVehiclePanel 和 VehicleControlSheet 改为纯 View 创建+数据绑定

**Tech Stack:** Java, Android WindowManager, ObjectAnimator, Hilt, VehicleState

---

## 文件结构总览

| 文件 | 操作 | 职责 |
|------|------|------|
| `ui/floatpanel/WindowOverlayManager.java` | **新建** | 状态机，管理 View add/remove/visibility |
| `ui/floatpanel/WindowOverlayService.java` | **新建** | Service，持有 WindowManager 生命周期 |
| `ui/floatpanel/FloatingVehiclePanel.java` | **重写** | 纯 View 创建+数据绑定，不管理显隐 |
| `ui/floatpanel/VehicleControlSheet.java` | **重写** | 取消 BottomSheetDialogFragment |
| `AndroidManifest.xml` | **修改** | 新增权限+Service |
| `ui/MainActivity.java` | **修改** | 简化 toggleCarPanel |
| `CarChatApp.java` | **修改** | 启动 Service |

---

## Task 1: 新建 WindowOverlayManager

**Files:**
- Create: `app/src/main/java/com/example/carchat/ui/floatpanel/WindowOverlayManager.java`

**依赖：** Task 3 (FloatingVehiclePanel), Task 4 (VehicleControlSheet)

- [ ] **Step 1: 创建 WindowOverlayManager 完整实现**

```java
package com.example.carchat.ui.floatpanel;

import android.animation.ObjectAnimator;
import android.content.Context;
import android.graphics.PixelFormat;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.widget.FrameLayout;
import android.widget.LinearLayout;

import com.example.carchat.R;
import com.example.carchat.domain.model.VehicleState;

import javax.inject.Inject;
import javax.inject.Singleton;

@Singleton
public class WindowOverlayManager {

    private WindowManager windowManager;
    private Context context;
    private boolean initialized = false;
    private boolean isAnimating = false;

    private View panelView;
    private View maskView;
    private FrameLayout sheetContainer;
    private View sheetContentView;

    private WindowManager.LayoutParams panelParams;
    private WindowManager.LayoutParams maskParams;
    private WindowManager.LayoutParams sheetParams;

    private FloatingVehiclePanel floatingPanel;
    private VehicleControlSheet controlSheet;

    private final VehicleState vehicleState;

    public enum State { HIDDEN, PANEL_SHOWN, SHEET_SHOWN }
    private State currentState = State.HIDDEN;

    @Inject
    public WindowOverlayManager(VehicleState vehicleState) {
        this.vehicleState = vehicleState;
    }

    public void init(Context context) {
        if (initialized) return;
        this.context = context.getApplicationContext();
        this.windowManager = (WindowManager) this.context.getSystemService(Context.WINDOW_SERVICE);
        initialized = true;

        if (!android.provider.Settings.canDrawOverlays(context)) return;

        createPanelView();
        createMaskView();
        createSheetView();

        windowManager.addView(panelView, panelParams);
        windowManager.addView(maskView, maskParams);
        windowManager.addView(sheetContainer, sheetParams);
    }

    public void release() {
        if (!initialized) return;
        initialized = false;

        if (floatingPanel != null) floatingPanel.detach();
        if (controlSheet != null) controlSheet.detach();

        if (panelView != null && panelView.getWindowToken() != null)
            windowManager.removeView(panelView);
        if (maskView != null && maskView.getWindowToken() != null)
            windowManager.removeView(maskView);
        if (sheetContainer != null && sheetContainer.getWindowToken() != null)
            windowManager.removeView(sheetContainer);

        panelView = null;
        maskView = null;
        sheetContainer = null;
    }

    public void togglePanel() {
        if (!initialized) return;
        switch (currentState) {
            case HIDDEN:
                showPanel();
                break;
            case PANEL_SHOWN:
                hidePanel();
                break;
            case SHEET_SHOWN:
                hideSheet();
                break;
        }
    }

    public void showSheet() {
        if (!initialized || currentState == State.SHEET_SHOWN || isAnimating) return;

        if (panelView != null) panelView.setVisibility(View.GONE);
        maskView.setVisibility(View.VISIBLE);
        sheetContainer.setVisibility(View.VISIBLE);

        int height = sheetContainer.getHeight();
        if (height == 0) {
            height = context.getResources().getDisplayMetrics().heightPixels * 65 / 100;
        }
        sheetContainer.setTranslationY(height);

        ObjectAnimator anim = ObjectAnimator.ofFloat(sheetContainer, "translationY", height, 0);
        anim.setDuration(250);
        anim.setInterpolator(new android.view.animation.DecelerateInterpolator(1.5f));
        anim.addListener(new android.animation.AnimatorListenerAdapter() {
            @Override public void onAnimationEnd(android.animation.Animator animation) {
                isAnimating = false;
            }
        });
        isAnimating = true;
        anim.start();

        currentState = State.SHEET_SHOWN;
    }

    public void hideSheet() {
        if (!initialized || currentState != State.SHEET_SHOWN || isAnimating) return;

        int height = context.getResources().getDisplayMetrics().heightPixels * 65 / 100;

        ObjectAnimator anim = ObjectAnimator.ofFloat(sheetContainer, "translationY", 0, height);
        anim.setDuration(250);
        anim.setInterpolator(new android.view.animation.AccelerateInterpolator(1.5f));
        anim.addListener(new android.animation.AnimatorListenerAdapter() {
            @Override public void onAnimationEnd(android.animation.Animator animation) {
                sheetContainer.setVisibility(View.GONE);
                maskView.setVisibility(View.GONE);
                if (panelView != null) panelView.setVisibility(View.VISIBLE);
                isAnimating = false;
            }
        });
        isAnimating = true;
        anim.start();

        currentState = State.PANEL_SHOWN;
    }

    public boolean isPanelShowing() {
        return currentState == State.PANEL_SHOWN;
    }

    public State getState() {
        return currentState;
    }

    private void showPanel() {
        if (panelView == null) return;
        panelView.setVisibility(View.VISIBLE);
        currentState = State.PANEL_SHOWN;
    }

    private void hidePanel() {
        if (panelView == null) return;
        panelView.setVisibility(View.GONE);
        currentState = State.HIDDEN;
    }

    private void createPanelView() {
        floatingPanel = new FloatingVehiclePanel(context, vehicleState);
        panelView = floatingPanel.createView();

        floatingPanel.setOnExpandListener(this::showSheet);
        floatingPanel.setOnCloseListener(this::hidePanel);

        // Default position: bottom-right
        panelParams = new WindowManager.LayoutParams(
            (int) (280 * context.getResources().getDisplayMetrics().density),
            WindowManager.LayoutParams.WRAP_CONTENT,
            android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O
                ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                : WindowManager.LayoutParams.TYPE_PHONE,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                | WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL
                | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN,
            PixelFormat.TRANSLUCENT);
        panelParams.gravity = Gravity.TOP | Gravity.START;
        panelParams.x = context.getResources().getDisplayMetrics().widthPixels - panelParams.width - 32;
        panelParams.y = context.getResources().getDisplayMetrics().heightPixels / 3;

        floatingPanel.attach();
    }

    private void createMaskView() {
        maskView = new View(context);
        maskView.setBackgroundColor(0x80000000);
        maskView.setVisibility(View.GONE);
        maskView.setOnClickListener(v -> hideSheet());

        maskParams = new WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O
                ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                : WindowManager.LayoutParams.TYPE_PHONE,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE,
            PixelFormat.TRANSLUCENT);
    }

    private void createSheetView() {
        controlSheet = new VehicleControlSheet(context, vehicleState);
        sheetContentView = controlSheet.createView();

        int sheetHeight = context.getResources().getDisplayMetrics().heightPixels * 65 / 100;

        sheetContainer = new FrameLayout(context);
        sheetContainer.setBackgroundResource(R.drawable.sheet_rounded_top);
        sheetContainer.addView(sheetContentView,
            new FrameLayout.LayoutParams(FrameLayout.LayoutParams.MATCH_PARENT, sheetHeight));
        sheetContainer.setVisibility(View.GONE);

        controlSheet.setOnDismissListener(this::hideSheet);

        sheetParams = new WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            sheetHeight,
            android.os.Build.VERSION.SDK_INT >= android.os.Build.VERSION_CODES.O
                ? WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY
                : WindowManager.LayoutParams.TYPE_PHONE,
            WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE
                | WindowManager.LayoutParams.FLAG_NOT_TOUCH_MODAL,
            PixelFormat.TRANSLUCENT);
        sheetParams.gravity = Gravity.BOTTOM;

        controlSheet.attach();
    }
}
```

- [ ] **Step 2: Commit**

```bash
git add app/src/main/java/com/example/carchat/ui/floatpanel/WindowOverlayManager.java
git commit -m "新建 WindowOverlayManager 系统悬浮窗状态管理器"
```

---

## Task 2: 新建 WindowOverlayService

**Files:**
- Create: `app/src/main/java/com/example/carchat/ui/floatpanel/WindowOverlayService.java`

**依赖：** Task 1

- [ ] **Step 1: 创建 WindowOverlayService**

```java
package com.example.carchat.ui.floatpanel;

import android.app.Service;
import android.content.Intent;
import android.os.IBinder;

import javax.inject.Inject;

import dagger.hilt.android.AndroidEntryPoint;

@AndroidEntryPoint
public class WindowOverlayService extends Service {

    @Inject
    WindowOverlayManager manager;

    @Override
    public void onCreate() {
        super.onCreate();
        manager.init(this);
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        return START_STICKY;
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    @Override
    public void onDestroy() {
        super.onDestroy();
        manager.release();
    }
}
```

- [ ] **Step 2: Commit**

```bash
git add app/src/main/java/com/example/carchat/ui/floatpanel/WindowOverlayService.java
git commit -m "新建 WindowOverlayService 管理悬浮窗生命周期"
```

---

## Task 3: 重写 FloatingVehiclePanel

**Files:**
- Modify: `app/src/main/java/com/example/carchat/ui/floatpanel/FloatingVehiclePanel.java`

**依赖：** Task 1 (被 Manager 调用)

- [ ] **Step 1: 重写 FloatingVehiclePanel**

完整覆盖现有文件：

```java
package com.example.carchat.ui.floatpanel;

import android.animation.ArgbEvaluator;
import android.animation.ObjectAnimator;
import android.animation.ValueAnimator;
import android.content.Context;
import android.view.LayoutInflater;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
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
    private WindowManager windowManager;
    private WindowManager.LayoutParams panelParams;
    private float dX, dY;

    private VehicleGaugeView gaugeBattery;
    private TextView tvRange, tvAc, tvDoor, btnExpand;
    private TextView tvMusic, tvNavi;
    private ImageButton btnClose;

    private int lastBattery = -1;
    private int lastRange = -1;
    private boolean lastAcOn = false;
    private String lastDoorSummary = "";

    private Runnable expandListener;
    private Runnable closeListener;

    public FloatingVehiclePanel(Context context, VehicleState vehicleState) {
        this.context = context.getApplicationContext();
        this.vehicleState = vehicleState;
    }

    public void setOnExpandListener(Runnable listener) {
        this.expandListener = listener;
    }

    public void setOnCloseListener(Runnable listener) {
        this.closeListener = listener;
    }

    public View createView() {
        panelView = LayoutInflater.from(context).inflate(R.layout.float_vehicle_panel, null);
        bindViews();
        setupDrag();
        setupButtons();
        bindData();
        return panelView;
    }

    public void attach() {
        vehicleState.addOnStateChangeListener(this::bindData);
    }

    public void detach() {
        vehicleState.removeOnStateChangeListener(this::bindData);
    }

    public void setWindowParams(WindowManager wm, WindowManager.LayoutParams params) {
        this.windowManager = wm;
        this.panelParams = params;
    }

    private void bindViews() {
        gaugeBattery = panelView.findViewById(R.id.gaugeBattery);
        tvRange = panelView.findViewById(R.id.tvRange);
        tvAc = panelView.findViewById(R.id.tvAc);
        tvDoor = panelView.findViewById(R.id.tvDoor);
        tvMusic = panelView.findViewById(R.id.tvMusic);
        tvNavi = panelView.findViewById(R.id.tvNavi);

        tvRange.setSelected(true);
        tvAc.setSelected(true);
        tvDoor.setSelected(true);
        btnExpand = panelView.findViewById(R.id.btnExpand);
        btnClose = panelView.findViewById(R.id.btnClosePanel);

        gaugeBattery.setColors(
            context.getColor(R.color.error),
            context.getColor(R.color.warning),
            context.getColor(R.color.success)
        );
        gaugeBattery.setEnabled(false);
    }

    private void setupButtons() {
        btnClose.setOnClickListener(v -> {
            if (closeListener != null) closeListener.run();
        });
        btnExpand.setOnClickListener(v -> {
            if (expandListener != null) expandListener.run();
        });
    }

    private void setupDrag() {
        View titleArea = (View) panelView.findViewById(R.id.btnClosePanel).getParent();
        titleArea.setOnTouchListener((v, event) -> {
            if (windowManager == null || panelParams == null) return false;
            switch (event.getAction()) {
                case MotionEvent.ACTION_DOWN:
                    dX = panelParams.x - event.getRawX();
                    dY = panelParams.y - event.getRawY();
                    return true;
                case MotionEvent.ACTION_MOVE:
                    float newX = event.getRawX() + dX;
                    float newY = event.getRawY() + dY;
                    int screenW = context.getResources().getDisplayMetrics().widthPixels;
                    int screenH = context.getResources().getDisplayMetrics().heightPixels;
                    int panelW = panelView.getWidth();
                    int panelH = panelView.getHeight();
                    panelParams.x = (int) Math.max(0, Math.min(newX, screenW - panelW));
                    panelParams.y = (int) Math.max(0, Math.min(newY, screenH - panelH));
                    windowManager.updateViewLayout(panelView, panelParams);
                    return true;
                default:
                    return false;
            }
        });
    }

    public void bindData() {
        if (panelView == null) return;

        List<String> changed = vehicleState.getLastChangedFields();

        int battery = vehicleState.getBattery();
        if (battery != lastBattery) {
            gaugeBattery.animateProgress(battery);
            lastBattery = battery;
        }

        int range = vehicleState.getRange();
        if (range != lastRange) {
            tvRange.setText(context.getString(R.string.vehicle_range_format, range));
            lastRange = range;
        }

        boolean acOn = vehicleState.isAcOn();
        if (acOn != lastAcOn || changed.contains("acOn") || changed.contains("acTemperature")
                || changed.contains("acMode") || changed.contains("acFanSpeed")) {
            tvAc.setText(vehicleState.getAcText());
            lastAcOn = acOn;
        }

        String doorSummary = vehicleState.getDoorLockStatus();
        if (!doorSummary.equals(lastDoorSummary)) {
            tvDoor.setText(summarizeDoors(doorSummary));
            lastDoorSummary = doorSummary;
        }

        if (vehicleState.hasMusic()) {
            String musicText = vehicleState.getMusicText();
            if (tvMusic.getVisibility() != View.VISIBLE) {
                tvMusic.setVisibility(View.VISIBLE);
            }
            if (!musicText.equals(tvMusic.getText().toString())) {
                animateTextChange(tvMusic, musicText);
            }
            tvMusic.setSelected(true);
        } else {
            if (tvMusic.getVisibility() != View.GONE) {
                tvMusic.setVisibility(View.GONE);
            }
        }

        if (vehicleState.hasNavi()) {
            String naviText = vehicleState.getNaviText();
            if (tvNavi.getVisibility() != View.VISIBLE) {
                tvNavi.setVisibility(View.VISIBLE);
            }
            if (!naviText.equals(tvNavi.getText().toString())) {
                animateTextChange(tvNavi, naviText);
            }
            tvNavi.setSelected(true);
        } else {
            if (tvNavi.getVisibility() != View.GONE) {
                tvNavi.setVisibility(View.GONE);
            }
        }

        for (String field : changed) {
            flashViewForField(field);
        }
        vehicleState.clearLastChangedFields();
    }

    private String summarizeDoors(String fullStatus) {
        if (fullStatus.contains("关闭已锁") && !fullStatus.contains("关闭解锁")) {
            return context.getString(R.string.vehicle_door_all_locked);
        }
        if (fullStatus.contains("关闭解锁") && !fullStatus.contains("关闭已锁")) {
            return context.getString(R.string.vehicle_door_all_unlocked);
        }
        return context.getString(R.string.vehicle_door_partial);
    }

    private void animateTextChange(TextView tv, String newText) {
        tv.animate().alpha(0f).setDuration(100).withEndAction(() -> {
            tv.setText(newText);
            tv.animate().alpha(1f).setDuration(100).start();
        }).start();
    }

    private void flashViewForField(String field) {
        if (field.equals("battery")) {
            flashBackground(gaugeBattery);
        } else if (field.equals("range") || field.equals("tirePressure")) {
            flashBackground(tvRange);
        } else if (field.startsWith("ac")) {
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
        ValueAnimator animator = ValueAnimator.ofObject(new ArgbEvaluator(),
            transparent, primary & 0x33FFFFFF, transparent);
        animator.setDuration(500);
        animator.addUpdateListener(animation ->
            view.setBackgroundColor((Integer) animation.getAnimatedValue()));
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

- [ ] **Step 2: Commit**

```bash
git add app/src/main/java/com/example/carchat/ui/floatpanel/FloatingVehiclePanel.java
git commit -m "重写 FloatingVehiclePanel 移除 Activity 依赖，改为纯 View 创建"
```

---

## Task 4: 重写 VehicleControlSheet

**Files:**
- Modify: `app/src/main/java/com/example/carchat/ui/floatpanel/VehicleControlSheet.java`

**依赖：** Task 1

- [ ] **Step 1: 重写 VehicleControlSheet — 取消 BottomSheetDialogFragment**

完整覆盖现有文件：

```java
package com.example.carchat.ui.floatpanel;

import android.content.Context;
import android.view.LayoutInflater;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageButton;

import com.example.carchat.R;
import com.example.carchat.domain.model.VehicleState;
import com.google.android.material.tabs.TabLayout;

import java.util.HashMap;
import java.util.Map;

public class VehicleControlSheet {

    private final Context context;
    private final VehicleState vehicleState;
    private View sheetView;
    private final Map<Integer, View> tabViews = new HashMap<>();
    private VehicleState.OnStateChangeListener stateListener;
    private FrameLayout contentContainer;
    private Runnable dismissListener;

    public VehicleControlSheet(Context context, VehicleState vehicleState) {
        this.context = context.getApplicationContext();
        this.vehicleState = vehicleState;
    }

    public void setOnDismissListener(Runnable listener) {
        this.dismissListener = listener;
    }

    public View createView() {
        sheetView = LayoutInflater.from(context)
            .inflate(R.layout.sheet_vehicle_control, null);

        ImageButton btnClose = sheetView.findViewById(R.id.btnCloseSheet);
        btnClose.setOnClickListener(v -> {
            if (dismissListener != null) dismissListener.run();
        });

        TabLayout tabLayout = sheetView.findViewById(R.id.tabLayout);
        contentContainer = sheetView.findViewById(R.id.sheetContentContainer);

        tabViews.clear();
        tabViews.put(0, new PowerTabView(context, vehicleState));
        tabViews.put(1, new DoorsTabView(context, vehicleState));
        tabViews.put(2, new ComfortTabView(context, vehicleState));
        tabViews.put(3, new LightsTabView(context, vehicleState));

        tabLayout.addTab(tabLayout.newTab().setText(context.getString(R.string.tab_power)));
        tabLayout.addTab(tabLayout.newTab().setText(context.getString(R.string.tab_doors)));
        tabLayout.addTab(tabLayout.newTab().setText(context.getString(R.string.tab_comfort)));
        tabLayout.addTab(tabLayout.newTab().setText(context.getString(R.string.tab_lights)));

        contentContainer.removeAllViews();
        contentContainer.addView(tabViews.get(0));

        tabLayout.addOnTabSelectedListener(new TabLayout.OnTabSelectedListener() {
            @Override
            public void onTabSelected(TabLayout.Tab tab) {
                View tabView = tabViews.get(tab.getPosition());
                contentContainer.removeAllViews();
                contentContainer.addView(tabView);
                refreshTab(tabView);
            }
            @Override public void onTabUnselected(TabLayout.Tab tab) {}
            @Override public void onTabReselected(TabLayout.Tab tab) {}
        });

        return sheetView;
    }

    public void attach() {
        stateListener = () -> {
            for (View v : tabViews.values()) {
                refreshTab(v);
            }
        };
        vehicleState.addOnStateChangeListener(stateListener);
    }

    public void detach() {
        if (stateListener != null) {
            vehicleState.removeOnStateChangeListener(stateListener);
        }
    }

    private void refreshTab(View tabView) {
        if (tabView instanceof PowerTabView) {
            ((PowerTabView) tabView).refresh();
        } else if (tabView instanceof DoorsTabView) {
            ((DoorsTabView) tabView).refresh();
        } else if (tabView instanceof ComfortTabView) {
            ((ComfortTabView) tabView).refresh();
        } else if (tabView instanceof LightsTabView) {
            ((LightsTabView) tabView).refresh();
        }
    }
}
```

- [ ] **Step 2: Commit**

```bash
git add app/src/main/java/com/example/carchat/ui/floatpanel/VehicleControlSheet.java
git commit -m "重写 VehicleControlSheet 取消 BottomSheetDialogFragment，改为纯 Java 类"
```

---

## Task 5: 更新 AndroidManifest.xml

**Files:**
- Modify: `app/src/main/AndroidManifest.xml`

**依赖：** Task 2

- [ ] **Step 1: 新增权限和 Service 声明**

在 `<manifest>` 内、`<application>` 前添加权限：

```xml
    <uses-permission android:name="android.permission.SYSTEM_ALERT_WINDOW" />
```

在 `</application>` 前添加 Service：

```xml
        <service
            android:name=".ui.floatpanel.WindowOverlayService"
            android:exported="false" />
```

完整 Manifest 变为：

```xml
<?xml version="1.0" encoding="utf-8"?>
<manifest xmlns:android="http://schemas.android.com/apk/res/android"
    xmlns:tools="http://schemas.android.com/tools">

    <uses-permission android:name="android.permission.INTERNET" />
    <uses-permission android:name="android.permission.READ_EXTERNAL_STORAGE"
        android:maxSdkVersion="32" />
    <uses-permission android:name="android.permission.SYSTEM_ALERT_WINDOW" />

    <application
        android:name=".CarChatApp"
        android:allowBackup="true"
        android:icon="@mipmap/ic_launcher"
        android:label="@string/app_name"
        android:supportsRtl="true"
        android:theme="@style/Theme.CarChat"
        android:exported="true">

        <activity
            android:name=".ui.MainActivity"
            android:exported="true"
            android:configChanges="orientation|screenSize"
            android:windowSoftInputMode="adjustResize">
            <intent-filter>
                <action android:name="android.intent.action.MAIN" />
                <category android:name="android.intent.category.LAUNCHER" />
            </intent-filter>
        </activity>
        <activity
            android:name=".ui.settings.SettingsActivity"
            android:exported="false"
            android:windowSoftInputMode="adjustResize" />
        <activity
            android:name=".ui.preview.ImagePreviewActivity"
            android:exported="false"
            android:configChanges="orientation|screenSize" />
        <service
            android:name=".ui.floatpanel.WindowOverlayService"
            android:exported="false" />
    </application>
</manifest>
```

- [ ] **Step 2: Commit**

```bash
git add app/src/main/AndroidManifest.xml
git commit -m "AndroidManifest 新增悬浮窗权限和 WindowOverlayService 声明"
```

---

## Task 6: 简化 MainActivity

**Files:**
- Modify: `app/src/main/java/com/example/carchat/ui/MainActivity.java`

**依赖：** Task 1

- [ ] **Step 1: 删除 FloatingVehiclePanel 创建逻辑，改用 WindowOverlayManager**

需要修改的位置：

1. 删除 `import com.example.carchat.ui.floatpanel.FloatingVehiclePanel;`
2. 删除 `import com.example.carchat.ui.floatpanel.VehicleControlSheet;`
3. 添加 `import com.example.carchat.ui.floatpanel.WindowOverlayManager;`
4. 添加 `import android.content.Intent;` `import android.net.Uri;` `import android.provider.Settings;`
5. 删除字段 `FloatingVehiclePanel vehiclePanel;` 和 `boolean wasPanelShowingBeforeSheet;`
6. 替换 `@Inject` 字段：删除 `VehicleState vehicleState;`（Manager 已有）
7. `toggleCarPanel()` 替换为：

```java
    @Inject
    WindowOverlayManager overlayManager;

    public void toggleCarPanel() {
        if (!Settings.canDrawOverlays(this)) {
            startActivity(new Intent(Settings.ACTION_MANAGE_OVERLAY_PERMISSION,
                Uri.parse("package:" + getPackageName())));
            return;
        }
        overlayManager.togglePanel();
    }
```

8. 删除 `showVehicleControlSheet()` 方法
9. `onCreate` 中删除 `@Inject VehicleState vehicleState;` 字段声明

- [ ] **Step 2: Commit**

```bash
git add app/src/main/java/com/example/carchat/ui/MainActivity.java
git commit -m "简化 MainActivity，悬浮窗改为 WindowOverlayManager 管理"
```

---

## Task 7: 更新 CarChatApp 启动 Service

**Files:**
- Modify: `app/src/main/java/com/example/carchat/CarChatApp.java`

**依赖：** Task 2

- [ ] **Step 1: 在 onCreate 中启动 Service**

在现有 `@HiltAndroidApp` Application 的 `onCreate()` 中添加：

```java
package com.example.carchat;

import android.app.Application;
import android.content.Intent;

import com.example.carchat.ui.floatpanel.WindowOverlayService;

import dagger.hilt.android.HiltAndroidApp;

@HiltAndroidApp
public class CarChatApp extends Application {

    @Override
    public void onCreate() {
        super.onCreate();
        startService(new Intent(this, WindowOverlayService.class));
    }
}
```

注意：现有 CarChatApp 没有重写 `onCreate()`，需要添加。

- [ ] **Step 2: Commit**

```bash
git add app/src/main/java/com/example/carchat/CarChatApp.java
git commit -m "CarChatApp 启动时自动启动 WindowOverlayService"
```

---

## Task 8: 整体编译验证

- [ ] **Step 1: 编译**

```bash
.\gradlew.bat assembleRelease
```

Expected: BUILD SUCCESSFUL

- [ ] **Step 2: 手动验证清单**

在真机/模拟器上验证：
- [ ] 首次点击车图标弹出悬浮窗权限对话框
- [ ] 授权后悬浮小窗显示
- [ ] 小窗可拖拽
- [ ] 点击展开 → 抽屉滑入
- [ ] 点击遮罩/关闭按钮 → 抽屉滑出/恢复小窗
- [ ] 关闭小窗后车图标可重新打开
- [ ] 切换到后台 → 小窗仍然可见
- [ ] 聊天触发控制 → 小窗数据实时更新
