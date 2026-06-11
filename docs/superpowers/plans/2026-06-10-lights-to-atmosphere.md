# 灯光Tab改为氛围Tab 实现计划

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task.

**Goal:** 删除6个灯光开关，将吸顶屏和音效从舒适区移至灯光区，灯光Tab更名为氛围

**Architecture:** LightsTabView 重写为氛围区（吸顶屏/音效/氛围灯），ComfortTabView 删除吸顶屏和音效

**Tech Stack:** Java, Android XML Layout

---

### Task 1: 删除 LightControlExecutor + 修改 ToolModule

**Files:**
- Delete: `app/src/main/java/com/example/carchat/domain/usecase/executors/LightControlExecutor.java`
- Modify: `app/src/main/java/com/example/carchat/di/ToolModule.java`

- [ ] **Step 1: 删除 LightControlExecutor.java**

```bash
Remove-Item -LiteralPath "app\src\main\java\com\example\carchat\domain\usecase\executors\LightControlExecutor.java"
```

- [ ] **Step 2: 修改 ToolModule.java**

2a: 从 `provideToolRegistry()` 方法签名中移除参数 `LightControlExecutor lightControl`

2b: 删除 `light_control` 的 registry.register() 调用块（约10行）

2c: 删除 import `com.example.carchat.domain.usecase.executors.LightControlExecutor;`

- [ ] **Step 3: 提交**

```bash
git add -A
git commit -m "删除LightControlExecutor，ToolModule取消light_control注册"
```

---

### Task 2: 重写 sheet_tab_lights.xml 布局

**Files:**
- Modify: `app/src/main/res/layout/sheet_tab_lights.xml`

- [ ] **Step 1: 替换整个文件**

```xml
<?xml version="1.0" encoding="utf-8"?>
<LinearLayout xmlns:android="http://schemas.android.com/apk/res/android"
    android:layout_width="match_parent"
    android:layout_height="wrap_content"
    android:orientation="vertical">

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

    <View
        android:layout_width="match_parent"
        android:layout_height="1dp"
        android:layout_marginVertical="12dp"
        android:background="@color/divider" />

    <!-- 氛围灯·颜色 -->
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
            android:text="颜色"
            android:textColor="@color/text_primary"
            android:textSize="14sp" />
        <LinearLayout
            android:id="@+id/ambientColorContainer"
            android:layout_width="wrap_content"
            android:layout_height="wrap_content"
            android:orientation="horizontal" />
    </LinearLayout>

    <!-- 氛围灯·模式 -->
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
            android:text="模式"
            android:textColor="@color/text_primary"
            android:textSize="14sp" />
        <LinearLayout
            android:id="@+id/ambientModeContainer"
            android:layout_width="wrap_content"
            android:layout_height="wrap_content"
            android:orientation="horizontal" />
    </LinearLayout>
</LinearLayout>
```

- [ ] **Step 2: 提交**

```bash
git add -A
git commit -m "重写sheet_tab_lights.xml：删除6个灯光开关，加入吸顶屏和音效"
```

---

### Task 3: 修改 sheet_tab_comfort.xml — 删除吸顶屏和音效

**Files:**
- Modify: `app/src/main/res/layout/sheet_tab_comfort.xml`

- [ ] **Step 1: 删除吸顶屏整块（含上方分割线和标题"吸顶屏"）**

找到吸顶屏区域（从 `<!-- 吸顶屏 -->` 注释到其 `</LinearLayout>` 闭合），连同它前面的 `<View>` 分割线一并删除。

- [ ] **Step 2: 删除音效整块（含上方分割线和标题"音效"）**

找到音效区域，连同它前面的 `<View>` 分割线一并删除。

- [ ] **Step 3: 提交**

```bash
git add -A
git commit -m "sheet_tab_comfort.xml：删除吸顶屏和音效"
```

---

### Task 4: 重写 LightsTabView.java

**Files:**
- Modify: `app/src/main/java/com/example/carchat/ui/floatpanel/LightsTabView.java`

- [ ] **Step 1: 替换整个文件**

```java
package com.example.carchat.ui.floatpanel;

import android.content.Context;
import android.util.TypedValue;
import android.widget.Button;
import android.widget.LinearLayout;

import com.example.carchat.R;
import com.example.carchat.domain.model.VehicleState;

public class LightsTabView extends LinearLayout {
    private final VehicleState vehicleState;
    private LinearLayout ceilingScreenContainer, soundEffectContainer;
    private LinearLayout ambientColorContainer, ambientModeContainer;

    public LightsTabView(Context context, VehicleState vehicleState) {
        super(context);
        this.vehicleState = vehicleState;
        init();
    }

    private void init() {
        inflate(getContext(), R.layout.sheet_tab_lights, this);
        setLayoutParams(new LayoutParams(LayoutParams.MATCH_PARENT, LayoutParams.WRAP_CONTENT));

        ceilingScreenContainer = findViewById(R.id.ceilingScreenContainer);
        soundEffectContainer = findViewById(R.id.soundEffectContainer);
        ambientColorContainer = findViewById(R.id.ambientColorContainer);
        ambientModeContainer = findViewById(R.id.ambientModeContainer);

        refresh();
    }

    public void refresh() {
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

        // 氛围灯颜色
        String curColor = vehicleState.getAmbientColor();
        String[] colors = {"off", "red", "blue"};
        String[] colorLabels = {"关闭", "红", "蓝"};
        buildThreeButtons(ambientColorContainer,
            colorLabels, colors,
            new boolean[]{curColor.equals("off"), curColor.equals("red"), curColor.equals("blue")},
            v -> { vehicleState.setAmbientColor(v); refresh(); });

        // 氛围灯模式
        String curMode = vehicleState.getAmbientMode();
        String[] modes = {"static", "breathing", "gradient"};
        String[] modeLabels = {"静态", "呼吸", "渐变"};
        buildThreeButtons(ambientModeContainer,
            modeLabels, modes,
            new boolean[]{curMode.equals("static"), curMode.equals("breathing"), curMode.equals("gradient")},
            v -> { vehicleState.setAmbientMode(v); refresh(); });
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
        for (int i = 0; i < labels.length; i++) {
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
}
```

- [ ] **Step 2: 提交**

```bash
git add -A
git commit -m "重写LightsTabView：删除6灯，加入吸顶屏和音效"
```

---

### Task 5: 修改 ComfortTabView.java — 删除吸顶屏和音效

**Files:**
- Modify: `app/src/main/java/com/example/carchat/ui/floatpanel/ComfortTabView.java`

- [ ] **Step 1: 删除字段声明**

删除：
```java
    private LinearLayout ceilingScreenContainer, soundEffectContainer;
```

如果它们和其他字段在同一行（如 `private LinearLayout acSwitchContainer, ... ceilingScreenContainer, soundEffectContainer;`），只删除 `ceilingScreenContainer, soundEffectContainer` 部分。

- [ ] **Step 2: 删除 findViewById**

删除 init() 中的：
```java
        ceilingScreenContainer = findViewById(R.id.ceilingScreenContainer);
        soundEffectContainer = findViewById(R.id.soundEffectContainer);
```

- [ ] **Step 3: 删除 refresh() 中的吸顶屏和音效代码块**

删除 refresh() 中的吸顶屏 buildTwoButtons 调用和音效 buildThreeButtons 调用（共约10行）。

- [ ] **Step 4: 提交**

```bash
git add -A
git commit -m "ComfortTabView：删除吸顶屏和音效"
```

---

### Task 6: 修改 sheet_vehicle_control.xml — 标题更名

**Files:**
- Modify: `app/src/main/res/layout/sheet_vehicle_control.xml`

- [ ] **Step 1: 将第三列标题从"灯光"改为"氛围"**

找到 `android:id="@+id/tvLightsTitle"` 的 TextView，将 `android:text="灯光"` 改为 `android:text="氛围"`。

- [ ] **Step 2: 提交**

```bash
git add -A
git commit -m "车辆控制中心第三列标题：灯光→氛围"
```

---

### Task 7: 编译验证

**Files:** 无

- [ ] **Step 1: 运行编译**

```bash
.\gradlew.bat assembleRelease
```

- [ ] **Step 2: 验证结果**

Expected: BUILD SUCCESSFUL

- [ ] **Step 3: 如有错误，修复并提交**

```bash
git add -A
git commit -m "编译修复"
```
