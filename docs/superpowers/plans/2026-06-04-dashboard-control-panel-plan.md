# 控制面板补全 — 实施计划

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task.

**Goal:** 将 VehicleState 缺失的 7 个模块（ECO/雨刷/后视镜/座椅/吸顶屏/音效/氛围灯）补充到现有 4 个控制面板 Tab 中

**Architecture:** 遵循现有模式 — TabView 继承 LinearLayout，构造接受 (Context, VehicleState)，UI 直接读写 VehicleState，无需新建 Executor

**Tech Stack:** Java, XML Layouts, VehicleState Singleton, Material 3

---

### Task 1: PowerTabView — 新增 ECO 模式

**Files:**
- Modify: `app/src/main/res/layout/sheet_tab_power.xml`
- Modify: `app/src/main/java/com/example/carchat/ui/floatpanel/PowerTabView.java`

- [ ] **Step 1: 修改 XML — 添加 ECO 模式行**

在 `sheet_tab_power.xml` 中 `tvTireLarge` 下方新增：

```xml
<LinearLayout
    android:layout_width="match_parent"
    android:layout_height="wrap_content"
    android:layout_marginTop="16dp"
    android:gravity="center_vertical"
    android:orientation="horizontal">

    <TextView
        android:layout_width="0dp"
        android:layout_height="wrap_content"
        android:layout_weight="1"
        android:text="驾驶模式"
        android:textColor="?android:textColorPrimary"
        android:textSize="16sp" />

    <TextView
        android:id="@+id/tvEcoMode"
        android:layout_width="wrap_content"
        android:layout_height="wrap_content"
        android:layout_marginEnd="12dp"
        android:text="标准模式"
        android:textColor="?android:textColorPrimary"
        android:textSize="14sp" />

    <com.google.android.material.button.MaterialButton
        android:id="@+id/btnEcoToggle"
        style="@style/Widget.Material3.Button.OutlinedButton"
        android:layout_width="wrap_content"
        android:layout_height="wrap_content"
        android:text="切换" />

</LinearLayout>
```

- [ ] **Step 2: 修改 Java — 绑定 ECO 模式**

在 `PowerTabView.java` 中添加：

```java
private TextView tvEcoMode;
private MaterialButton btnEcoToggle;

// 在 init() 中：
tvEcoMode = findViewById(R.id.tvEcoMode);
btnEcoToggle = findViewById(R.id.btnEcoToggle);
btnEcoToggle.setOnClickListener(v -> {
    boolean eco = !vehicleState.isEcoMode();
    vehicleState.setEcoMode(eco);
    refresh();
});

// 在 refresh() 末尾添加：
tvEcoMode.setText(vehicleState.isEcoMode() ? "ECO 节能" : "标准模式");
```

- [ ] **Step 3: 编译验证**

```powershell
.\gradlew.bat :app:compileReleaseJavaWithJavac --no-daemon
```

---

### Task 2: DoorsTabView — 新增雨刷 + 后视镜

**Files:**
- Modify: `app/src/main/res/layout/sheet_tab_doors.xml`
- Modify: `app/src/main/java/com/example/carchat/ui/floatpanel/DoorsTabView.java`

- [ ] **Step 1: 修改 XML — 添加雨刷和后视镜容器**

在 `sheet_tab_doors.xml` 中 windowContainer 下方新增：

```xml
<View
    android:layout_width="match_parent"
    android:layout_height="1dp"
    android:layout_marginTop="16dp"
    android:layout_marginBottom="16dp"
    android:background="@color/divider" />

<TextView
    android:layout_width="wrap_content"
    android:layout_height="wrap_content"
    android:text="雨刷"
    android:textColor="?android:textColorPrimary"
    android:textSize="16sp"
    android:textStyle="bold" />

<LinearLayout
    android:id="@+id/wiperContainer"
    android:layout_width="match_parent"
    android:layout_height="wrap_content"
    android:orientation="vertical" />

<View
    android:layout_width="match_parent"
    android:layout_height="1dp"
    android:layout_marginTop="16dp"
    android:layout_marginBottom="16dp"
    android:background="@color/divider" />

<TextView
    android:layout_width="wrap_content"
    android:layout_height="wrap_content"
    android:text="后视镜"
    android:textColor="?android:textColorPrimary"
    android:textSize="16sp"
    android:textStyle="bold" />

<LinearLayout
    android:id="@+id/mirrorContainer"
    android:layout_width="match_parent"
    android:layout_height="wrap_content"
    android:orientation="vertical" />
```

- [ ] **Step 2: 修改 Java — 添加雨刷和后视镜逻辑**

在 `DoorsTabView.java` 中添加 `wiperContainer` 和 `mirrorContainer` 字段。

在 `refresh()` 末尾追加：

**雨刷部分：**
```java
// 雨刷
wiperContainer.removeAllViews();
String[] wiperPositions = {"front", "rear"};
String[] wiperLabels = {"前雨刷", "后雨刷"};
String[] wiperModes = {"关闭", "低速", "高速", "自动"};
String[] wiperKeys = {"off", "low", "high", "auto"};
for (int i = 0; i < 2; i++) {
    final int idx = i;
    String cur = i == 0 ? vehicleState.getWiperText(0) : vehicleState.getWiperText(1);
    String curMode = cur.contains("关闭") ? "关闭" : (cur.contains("低速") ? "低速" : (cur.contains("高速") ? "高速" : "自动"));
    
    LinearLayout row = new LinearLayout(getContext());
    row.setOrientation(LinearLayout.HORIZONTAL);
    row.setGravity(Gravity.CENTER_VERTICAL);
    row.setPadding(0, dpToPx(8), 0, dpToPx(8));
    
    TextView label = new TextView(getContext());
    label.setText(wiperLabels[i]);
    label.setTextColor(getContext().getColor(R.color.text_primary));
    label.setTextSize(14);
    LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0, WRAP_CONTENT, 1);
    label.setLayoutParams(lp);
    row.addView(label);
    
    for (int j = 0; j < 4; j++) {
        String mode = wiperModes[j];
        String key = wiperKeys[j];
        Button btn = createSegmentButton(mode, mode.equals(curMode));
        final int pIdx = idx;
        final String wKey = key;
        btn.setOnClickListener(v -> {
            vehicleState.setWiper(wiperPositions[pIdx], wKey);
            refresh();
        });
        row.addView(btn);
    }
    wiperContainer.addView(row);
}
```

**后视镜部分：**
```java
// 后视镜
mirrorContainer.removeAllViews();
String[] mirrorSides = {"left", "right"};
String[] mirrorLabels = {"左后视镜", "右后视镜"};
for (int i = 0; i < 2; i++) {
    final int idx = i;
    boolean folded = vehicleState.getMirrorText(idx).contains("折叠");
    boolean heating = false; // using getMirrorStatus
    String mirrorStatus = vehicleState.getMirrorStatus();
    // 解析 heating 状态
    if (i == 0) {
        heating = mirrorStatus.contains("加热开启") && mirrorStatus.indexOf("加热开启") < mirrorStatus.indexOf("右");
    } else {
        heating = mirrorStatus.contains("加热开启") && mirrorStatus.lastIndexOf("加热开启") > mirrorStatus.indexOf("右");
    }
    
    // 折叠行
    LinearLayout foldRow = new LinearLayout(getContext());
    foldRow.setOrientation(LinearLayout.HORIZONTAL);
    foldRow.setGravity(Gravity.CENTER_VERTICAL);
    foldRow.setPadding(0, dpToPx(8), 0, dpToPx(8));
    TextView foldLabel = new TextView(getContext());
    foldLabel.setText(mirrorLabels[i] + " 折叠");
    foldLabel.setTextColor(getContext().getColor(R.color.text_primary));
    foldLabel.setTextSize(14);
    LinearLayout.LayoutParams flp = new LinearLayout.LayoutParams(0, WRAP_CONTENT, 1);
    foldLabel.setLayoutParams(flp);
    foldRow.addView(foldLabel);
    Button foldOn = createToggleButton("折叠", folded);
    Button foldOff = createToggleButton("正常", !folded);
    final boolean fFolded = folded;
    foldOn.setOnClickListener(v -> {
        vehicleState.setMirrorFold(mirrorSides[idx], true);
        refresh();
    });
    foldOff.setOnClickListener(v -> {
        vehicleState.setMirrorFold(mirrorSides[idx], false);
        refresh();
    });
    foldRow.addView(foldOn);
    foldRow.addView(foldOff);
    mirrorContainer.addView(foldRow);
    
    // 加热行
    LinearLayout heatRow = new LinearLayout(getContext());
    heatRow.setOrientation(LinearLayout.HORIZONTAL);
    heatRow.setGravity(Gravity.CENTER_VERTICAL);
    heatRow.setPadding(0, dpToPx(8), 0, dpToPx(8));
    TextView heatLabel = new TextView(getContext());
    heatLabel.setText(mirrorLabels[i] + " 加热");
    heatLabel.setTextColor(getContext().getColor(R.color.text_primary));
    heatLabel.setTextSize(14);
    LinearLayout.LayoutParams hlp = new LinearLayout.LayoutParams(0, WRAP_CONTENT, 1);
    heatLabel.setLayoutParams(hlp);
    heatRow.addView(heatLabel);
    Button heatOn = createToggleButton("开启", heating);
    Button heatOff = createToggleButton("关闭", !heating);
    final boolean fHeating = heating;
    heatOn.setOnClickListener(v -> {
        vehicleState.setMirrorHeating(mirrorSides[idx], true);
        refresh();
    });
    heatOff.setOnClickListener(v -> {
        vehicleState.setMirrorHeating(mirrorSides[idx], false);
        refresh();
    });
    heatRow.addView(heatOn);
    heatRow.addView(heatOff);
    mirrorContainer.addView(heatRow);
}
```

同时需要添加 `getMirrorStatus()` 方法来提取加热状态。由于 `getMirrorStatus()` 返回字符串很难解析，改用直接读取 VehicleState 内部状态。需要在 VehicleState.java 中添加：

```java
public boolean isLeftMirrorFolded() { return leftMirrorFolded; }
public boolean isRightMirrorFolded() { return rightMirrorFolded; }
public boolean isLeftMirrorHeating() { return leftMirrorHeating; }
public boolean isRightMirrorHeating() { return rightMirrorHeating; }
```

- [ ] **Step 3: 编译验证**

```powershell
.\gradlew.bat :app:compileReleaseJavaWithJavac --no-daemon
```

---

### Task 3: ComfortTabView — 新增座椅 + 吸顶屏 + 音效

**Files:**
- Modify: `app/src/main/res/layout/sheet_tab_comfort.xml`
- Modify: `app/src/main/java/com/example/carchat/ui/floatpanel/ComfortTabView.java`

- [ ] **Step 1: 修改 XML — 添加座椅/吸顶屏/音效区域**

在 `sheet_tab_comfort.xml` 风量区域之后添加：

```xml
<View android:layout_width="match_parent" android:layout_height="1dp" android:layout_marginTop="16dp" android:layout_marginBottom="16dp" android:background="@color/divider" />

<TextView android:layout_width="wrap_content" android:layout_height="wrap_content" android:text="座椅" android:textColor="?android:textColorPrimary" android:textSize="16sp" android:textStyle="bold" />

<!-- 主驾座椅 -->
<LinearLayout android:layout_width="match_parent" android:layout_height="wrap_content" android:orientation="horizontal" android:gravity="center_vertical" android:layout_marginTop="8dp">
    <TextView android:layout_width="0dp" android:layout_height="wrap_content" android:layout_weight="1" android:text="主驾 位置" android:textColor="?android:textColorPrimary" android:textSize="14sp" />
    <Spinner android:id="@+id/spinnerDriverPosition" android:layout_width="120dp" android:layout_height="48dp" />
</LinearLayout>

<LinearLayout android:layout_width="match_parent" android:layout_height="wrap_content" android:orientation="horizontal" android:gravity="center_vertical" android:layout_marginTop="4dp">
    <TextView android:layout_width="0dp" android:layout_height="wrap_content" android:layout_weight="1" android:text="主驾 加热" android:textColor="?android:textColorPrimary" android:textSize="14sp" />
    <Button android:id="@+id/btnDriverHeatDown" style="@style/Widget.Material3.Button.OutlinedButton" android:layout_width="40dp" android:layout_height="40dp" android:text="−" android:textSize="18sp" />
    <TextView android:id="@+id/tvDriverHeat" android:layout_width="wrap_content" android:layout_height="wrap_content" android:minWidth="40dp" android:gravity="center" android:text="0" android:textColor="?android:textColorPrimary" android:textSize="16sp" />
    <Button android:id="@+id/btnDriverHeatUp" style="@style/Widget.Material3.Button.OutlinedButton" android:layout_width="40dp" android:layout_height="40dp" android:text="+" android:textSize="18sp" />
</LinearLayout>

<!-- 副驾座椅 -->
<LinearLayout android:layout_width="match_parent" android:layout_height="wrap_content" android:orientation="horizontal" android:gravity="center_vertical" android:layout_marginTop="8dp">
    <TextView android:layout_width="0dp" android:layout_height="wrap_content" android:layout_weight="1" android:text="副驾 位置" android:textColor="?android:textColorPrimary" android:textSize="14sp" />
    <Spinner android:id="@+id/spinnerPassengerPosition" android:layout_width="120dp" android:layout_height="48dp" />
</LinearLayout>

<LinearLayout android:layout_width="match_parent" android:layout_height="wrap_content" android:orientation="horizontal" android:gravity="center_vertical" android:layout_marginTop="4dp">
    <TextView android:layout_width="0dp" android:layout_height="wrap_content" android:layout_weight="1" android:text="副驾 加热" android:textColor="?android:textColorPrimary" android:textSize="14sp" />
    <Button android:id="@+id/btnPassengerHeatDown" style="@style/Widget.Material3.Button.OutlinedButton" android:layout_width="40dp" android:layout_height="40dp" android:text="−" android:textSize="18sp" />
    <TextView android:id="@+id/tvPassengerHeat" android:layout_width="wrap_content" android:layout_height="wrap_content" android:minWidth="40dp" android:gravity="center" android:text="0" android:textColor="?android:textColorPrimary" android:textSize="16sp" />
    <Button android:id="@+id/btnPassengerHeatUp" style="@style/Widget.Material3.Button.OutlinedButton" android:layout_width="40dp" android:layout_height="40dp" android:text="+" android:textSize="18sp" />
</LinearLayout>

<!-- 后排状态 -->
<LinearLayout android:layout_width="match_parent" android:layout_height="wrap_content" android:orientation="horizontal" android:gravity="center_vertical" android:layout_marginTop="8dp">
    <TextView android:layout_width="0dp" android:layout_height="wrap_content" android:layout_weight="1" android:text="后排状态" android:textColor="?android:textColorPrimary" android:textSize="14sp" />
    <TextView android:id="@+id/tvRearSeats" android:layout_width="wrap_content" android:layout_height="wrap_content" android:text="左后: 标准  右后: 标准" android:textColor="?android:textColorSecondary" android:textSize="14sp" />
</LinearLayout>

<View android:layout_width="match_parent" android:layout_height="1dp" android:layout_marginTop="16dp" android:layout_marginBottom="16dp" android:background="@color/divider" />

<TextView android:layout_width="wrap_content" android:layout_height="wrap_content" android:text="吸顶屏" android:textColor="?android:textColorPrimary" android:textSize="16sp" android:textStyle="bold" />

<LinearLayout android:layout_width="match_parent" android:layout_height="wrap_content" android:orientation="horizontal" android:gravity="center_vertical" android:layout_marginTop="8dp">
    <TextView android:layout_width="0dp" android:layout_height="wrap_content" android:layout_weight="1" android:text="开关" android:textColor="?android:textColorPrimary" android:textSize="14sp" />
    <com.google.android.material.materialswitch.MaterialSwitch android:id="@+id/switchCeilingScreen" android:layout_width="wrap_content" android:layout_height="wrap_content" />
</LinearLayout>

<View android:layout_width="match_parent" android:layout_height="1dp" android:layout_marginTop="16dp" android:layout_marginBottom="16dp" android:background="@color/divider" />

<TextView android:layout_width="wrap_content" android:layout_height="wrap_content" android:text="音效" android:textColor="?android:textColorPrimary" android:textSize="16sp" android:textStyle="bold" />

<LinearLayout android:layout_width="match_parent" android:layout_height="wrap_content" android:orientation="horizontal" android:gravity="center_vertical" android:layout_marginTop="8dp">
    <TextView android:layout_width="0dp" android:layout_height="wrap_content" android:layout_weight="1" android:text="当前音效" android:textColor="?android:textColorPrimary" android:textSize="14sp" />
    <Spinner android:id="@+id/spinnerSoundEffect" android:layout_width="160dp" android:layout_height="48dp" />
</LinearLayout>
```

- [ ] **Step 2: 修改 Java — 绑定全部新控件**

在 `ComfortTabView.java` 中添加字段并绑定。

座椅位置 Spinner 选项：`["标准","前移","后移","躺平"]`，映射键：`["标准","前移1","后移1","躺平"]`。

音效 Spinner 选项：`["关闭","白噪音","雨声","海浪","溪流","鸟鸣"]`，映射键：`["off","white_noise","rain","ocean","stream","birdsong"]`。

在 init() 中：
```java
// 主驾位置
spinnerDriverPosition = findViewById(R.id.spinnerDriverPosition);
spinnerDriverPosition.setAdapter(new ArrayAdapter<>(getContext(), android.R.layout.simple_spinner_item,
    new String[]{"标准", "前移", "后移", "躺平"}));
// 副驾位置
spinnerPassengerPosition = findViewById(R.id.spinnerPassengerPosition);
spinnerPassengerPosition.setAdapter(...);

// 主驾加热 ± 按钮
// ...

// 吸顶屏
switchCeilingScreen = findViewById(R.id.switchCeilingScreen);
switchCeilingScreen.setOnCheckedChangeListener((btn, on) -> {
    vehicleState.setCeilingScreenOn(on);
    refresh();
});

// 音效
spinnerSoundEffect = findViewById(R.id.spinnerSoundEffect);
spinnerSoundEffect.setAdapter(new ArrayAdapter<>(getContext(), android.R.layout.simple_spinner_item,
    new String[]{"关闭", "白噪音", "雨声", "海浪", "溪流", "鸟鸣"}));
String[] soundKeys = {"off", "white_noise", "rain", "ocean", "stream", "birdsong"};
spinnerSoundEffect.setOnItemSelectedListener(...);
```

在 refresh() 中添加座椅/吸顶屏/音效状态刷新逻辑。

- [ ] **Step 3: 编译验证**

```powershell
.\gradlew.bat :app:compileReleaseJavaWithJavac --no-daemon
```

---

### Task 4: LightsTabView — 新增氛围灯

**Files:**
- Modify: `app/src/main/res/layout/sheet_tab_lights.xml`
- Modify: `app/src/main/java/com/example/carchat/ui/floatpanel/LightsTabView.java`

- [ ] **Step 1: 修改 XML — 添加氛围灯容器**

在 `sheet_tab_lights.xml` 的 `lightsContainer` 下新增：

```xml
<View
    android:layout_width="match_parent"
    android:layout_height="1dp"
    android:layout_marginTop="16dp"
    android:layout_marginBottom="16dp"
    android:background="@color/divider" />

<TextView
    android:layout_width="wrap_content"
    android:layout_height="wrap_content"
    android:text="氛围灯"
    android:textColor="?android:textColorPrimary"
    android:textSize="16sp"
    android:textStyle="bold" />

<LinearLayout
    android:id="@+id/ambientContainer"
    android:layout_width="match_parent"
    android:layout_height="wrap_content"
    android:orientation="vertical" />
```

- [ ] **Step 2: 修改 Java — 添加氛围灯逻辑**

在 `LightsTabView.java` 的 `refresh()` 末尾追加：

```java
// 氛围灯
ambientContainer.removeAllViews();
String[] colors = {"off", "red", "blue", "green", "purple", "yellow", "white"};
String[] colorLabels = {"关闭", "红", "蓝", "绿", "紫", "黄", "白"};
String curColor = vehicleState.getAmbientColor();

// 颜色行
LinearLayout colorRow = new LinearLayout(getContext());
colorRow.setOrientation(LinearLayout.HORIZONTAL);
colorRow.setGravity(Gravity.CENTER_VERTICAL);
colorRow.setPadding(0, dpToPx(8), 0, dpToPx(8));

TextView colorLabel = new TextView(getContext());
colorLabel.setText("颜色");
colorLabel.setTextColor(getContext().getColor(R.color.text_primary));
colorLabel.setTextSize(14);
LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(0, WRAP_CONTENT, 1);
colorLabel.setLayoutParams(clp);
colorRow.addView(colorLabel);

for (int i = 0; i < colors.length; i++) {
    String c = colors[i];
    String l = colorLabels[i];
    Button btn = createSegmentButton(l, c.equals(curColor));
    final String fColor = c;
    btn.setOnClickListener(v -> {
        vehicleState.setAmbientColor(fColor);
        refresh();
    });
    colorRow.addView(btn);
}
ambientContainer.addView(colorRow);

// 模式行
LinearLayout modeRow = new LinearLayout(getContext());
modeRow.setOrientation(LinearLayout.HORIZONTAL);
modeRow.setGravity(Gravity.CENTER_VERTICAL);
modeRow.setPadding(0, dpToPx(8), 0, dpToPx(8));

TextView modeLabel = new TextView(getContext());
modeLabel.setText("模式");
modeLabel.setTextColor(getContext().getColor(R.color.text_primary));
modeLabel.setTextSize(14);
LinearLayout.LayoutParams mlp = new LinearLayout.LayoutParams(0, WRAP_CONTENT, 1);
modeLabel.setLayoutParams(mlp);
modeRow.addView(modeLabel);

String curMode = vehicleState.getAmbientMode();
String[] modes = {"static", "breathing", "gradient"};
String[] modeLabels = {"静态", "呼吸", "渐变"};
for (int i = 0; i < modes.length; i++) {
    String m = modes[i];
    String ml = modeLabels[i];
    Button btn = createSegmentButton(ml, m.equals(curMode));
    final String fMode = m;
    btn.setOnClickListener(v -> {
        vehicleState.setAmbientMode(fMode);
        refresh();
    });
    modeRow.addView(btn);
}
ambientContainer.addView(modeRow);
```

- [ ] **Step 3: 编译验证**

```powershell
.\gradlew.bat :app:compileReleaseJavaWithJavac --no-daemon
```

---

### Task 5: VehicleState — 新增后视镜独立 getter

**Files:**
- Modify: `app/src/main/java/com/example/carchat/domain/model/VehicleState.java`

- [ ] **Step 1: 新增 4 个 getter**

在 VehicleState 后视镜区域添加：

```java
public boolean isLeftMirrorFolded() { return leftMirrorFolded; }
public boolean isRightMirrorFolded() { return rightMirrorFolded; }
public boolean isLeftMirrorHeating() { return leftMirrorHeating; }
public boolean isRightMirrorHeating() { return rightMirrorHeating; }
```

- [ ] **Step 2: 编译验证**

```powershell
.\gradlew.bat :app:compileReleaseJavaWithJavac --no-daemon
```

---

### Task 6: VehicleControlSheet — 新增 refresh 分支

**Files:**
- Modify: `app/src/main/java/com/example/carchat/ui/floatpanel/VehicleControlSheet.java`

- [ ] **Step 1: 确认 refreshTab 无遗漏**

`refreshTab()` 已通过 `instanceof` 处理所有 TabView。确认新增的子控件都在各 TabView 的 `refresh()` 方法中正确处理即可，VehicleControlSheet 本身无需改动。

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
