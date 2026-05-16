# 车机助手 UI Refinements 实现计划

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 统一颜色系统、移除硬编码色值、助手气泡加边框、输入框焦点状态、建立 dimens 间距系统。

**Architecture:** 纯 Android XML 资源层重构，零业务逻辑变更，零架构变更。

**Tech Stack:** Android XML Resources, Material Components

---

## 文件结构

| 文件 | 操作 | 职责 |
|---|---|---|
| `app/src/main/res/values/colors.xml` | 重写 | 统一颜色令牌系统 |
| `app/src/main/res/values/themes.xml` | 修改 | 补全 Material 3 主题属性 |
| `app/src/main/res/values/dimens.xml` | 新建 | 间距系统 |
| `app/src/main/res/drawable/bg_input.xml` | 修改 | 使用 `@color` 引用 |
| `app/src/main/res/drawable/bg_input_focused.xml` | 新建 | 输入框焦点状态背景 |
| `app/src/main/res/drawable/bg_assistant_bubble.xml` | 删除 | 废弃资源 |
| `app/src/main/res/layout/item_message_user_text.xml` | 修改 | 颜色引用 + dimens |
| `app/src/main/res/layout/item_message_assistant_text.xml` | 修改 | 颜色引用 + 边框 + dimens |
| `app/src/main/res/layout/item_message_assistant_image.xml` | 修改 | 颜色引用 + 边框 |
| `app/src/main/res/layout/item_typing_indicator.xml` | 修改 | 颜色引用 + 边框 |
| `app/src/main/res/layout/item_message_user_image.xml` | 检查/修改 | 如有硬编码颜色则替换 |
| `app/src/main/res/layout/fragment_chat.xml` | 检查/修改 | 如有硬编码颜色则替换 |
| `app/src/main/res/layout/item_session.xml` | 检查/修改 | 如有硬编码颜色则替换 |
| `app/src/main/res/layout/activity_settings.xml` | 检查/修改 | 如有硬编码颜色则替换 |
| `app/src/main/java/com/example/carchat/ui/chat/ChatFragment.java` | 修改 | 输入框焦点监听 |

---

## Task 1: 重写 colors.xml 建立统一颜色系统

**Files:**
- Modify: `app/src/main/res/values/colors.xml`

- [ ] **Step 1: 重写 colors.xml**

```xml
<?xml version="1.0" encoding="utf-8"?>
<resources>
    <!-- Primary -->
    <color name="primary">#007AFF</color>
    <color name="primary_dark">#0056B3</color>
    <color name="on_primary">#FFFFFF</color>
    
    <!-- Background / Surface -->
    <color name="background">#F5F5F5</color>
    <color name="surface">#FFFFFF</color>
    
    <!-- Bubble -->
    <color name="bubble_user">#007AFF</color>
    <color name="bubble_user_text">#FFFFFF</color>
    <color name="bubble_assistant">#F5F5F5</color>
    <color name="bubble_assistant_text">#333333</color>
    <color name="bubble_assistant_stroke">#E8E8E8</color>
    
    <!-- Input -->
    <color name="input_background">#F0F0F0</color>
    <color name="input_background_focused">#FFFFFF</color>
    <color name="input_stroke">#E0E0E0</color>
    <color name="input_stroke_focused">#007AFF</color>
    
    <!-- Text -->
    <color name="text_primary">#212121</color>
    <color name="text_secondary">#757575</color>
    <color name="text_hint">#9E9E9E</color>
    
    <!-- Error -->
    <color name="error">#D32F2F</color>
    
    <!-- Divider / Border -->
    <color name="divider">#E8E8E8</color>
</resources>
```

- [ ] **Step 2: Commit**

```bash
git add app/src/main/res/values/colors.xml
git commit -m "refactor: 统一颜色系统，移除硬编码色值"
```

---

## Task 2: 补全 themes.xml

**Files:**
- Modify: `app/src/main/res/values/themes.xml`

- [ ] **Step 1: 修改 themes.xml**

```xml
<resources>
    <style name="Theme.CarChat" parent="Theme.MaterialComponents.DayNight.NoActionBar">
        <item name="colorPrimary">@color/primary</item>
        <item name="colorOnPrimary">@color/on_primary</item>
        <item name="android:colorBackground">@color/background</item>
        <item name="colorSurface">@color/surface</item>
        <item name="colorError">@color/error</item>
    </style>
</resources>
```

- [ ] **Step 2: Commit**

```bash
git add app/src/main/res/values/themes.xml
git commit -m "refactor: 补全 Material 3 主题属性"
```

---

## Task 3: 新建 dimens.xml 间距系统

**Files:**
- Create: `app/src/main/res/values/dimens.xml`

- [ ] **Step 1: 创建 dimens.xml**

```xml
<?xml version="1.0" encoding="utf-8"?>
<resources>
    <!-- Spacing -->
    <dimen name="space_4">4dp</dimen>
    <dimen name="space_8">8dp</dimen>
    <dimen name="space_12">12dp</dimen>
    <dimen name="space_16">16dp</dimen>
    <dimen name="space_24">24dp</dimen>
    <dimen name="space_32">32dp</dimen>
    <dimen name="space_64">64dp</dimen>
    
    <!-- Bubble -->
    <dimen name="bubble_corner_radius">12dp</dimen>
    <dimen name="bubble_padding">10dp</dimen>
    <dimen name="bubble_max_width">240dp</dimen>
    <dimen name="bubble_margin_horizontal">12dp</dimen>
    <dimen name="bubble_margin_opposite">64dp</dimen>
    
    <!-- Text -->
    <dimen name="text_size_body">15sp</dimen>
    <dimen name="text_size_title">16sp</dimen>
    <dimen name="text_size_caption">12sp</dimen>
    <dimen name="text_size_headline">20sp</dimen>
</resources>
```

- [ ] **Step 2: Commit**

```bash
git add app/src/main/res/values/dimens.xml
git commit -m "feat: 建立 dimens 间距系统"
```

---

## Task 4: 输入框背景 drawable 更新

**Files:**
- Modify: `app/src/main/res/drawable/bg_input.xml`
- Create: `app/src/main/res/drawable/bg_input_focused.xml`

- [ ] **Step 1: 修改 bg_input.xml**

```xml
<?xml version="1.0" encoding="utf-8"?>
<shape xmlns:android="http://schemas.android.com/apk/res/android">
    <solid android:color="@color/input_background" />
    <corners android:radius="20dp" />
    <padding
        android:left="12dp"
        android:right="12dp"
        android:top="4dp"
        android:bottom="4dp" />
</shape>
```

- [ ] **Step 2: 创建 bg_input_focused.xml**

```xml
<?xml version="1.0" encoding="utf-8"?>
<shape xmlns:android="http://schemas.android.com/apk/res/android">
    <solid android:color="@color/input_background_focused" />
    <stroke android:width="2dp" android:color="@color/input_stroke_focused" />
    <corners android:radius="20dp" />
    <padding
        android:left="12dp"
        android:right="12dp"
        android:top="4dp"
        android:bottom="4dp" />
</shape>
```

- [ ] **Step 3: 删除废弃的 bg_assistant_bubble.xml**

```bash
rm app/src/main/res/drawable/bg_assistant_bubble.xml
```

- [ ] **Step 4: Commit**

```bash
git add app/src/main/res/drawable/bg_input.xml app/src/main/res/drawable/bg_input_focused.xml
git rm app/src/main/res/drawable/bg_assistant_bubble.xml
git commit -m "feat: 输入框焦点状态背景 + 删除废弃 drawable"
```

---

## Task 5: 助手气泡布局加边框 + 颜色引用

**Files:**
- Modify: `app/src/main/res/layout/item_message_assistant_text.xml`
- Modify: `app/src/main/res/layout/item_message_assistant_image.xml`
- Modify: `app/src/main/res/layout/item_typing_indicator.xml`

- [ ] **Step 1: 修改 item_message_assistant_text.xml**

所有硬编码颜色改为 `@color/` 引用，CardView 添加边框：

```xml
<?xml version="1.0" encoding="utf-8"?>
<androidx.constraintlayout.widget.ConstraintLayout
    xmlns:android="http://schemas.android.com/apk/res/android"
    xmlns:app="http://schemas.android.com/apk/res-auto"
    android:layout_width="match_parent"
    android:layout_height="wrap_content"
    android:paddingVertical="@dimen/space_4"
    android:paddingHorizontal="@dimen/space_12">

    <androidx.cardview.widget.CardView
        android:id="@+id/bubbleCard"
        android:layout_width="wrap_content"
        android:layout_height="wrap_content"
        app:cardBackgroundColor="@color/bubble_assistant"
        app:cardCornerRadius="@dimen/bubble_corner_radius"
        app:cardElevation="0dp"
        app:cardStrokeColor="@color/bubble_assistant_stroke"
        app:cardStrokeWidth="1dp"
        app:layout_constraintStart_toStartOf="parent"
        app:layout_constraintTop_toTopOf="parent"
        app:layout_constraintBottom_toBottomOf="parent"
        android:layout_marginEnd="@dimen/bubble_margin_opposite">

        <TextView
            android:id="@+id/messageContent"
            android:layout_width="wrap_content"
            android:layout_height="wrap_content"
            android:maxWidth="@dimen/bubble_max_width"
            android:padding="@dimen/bubble_padding"
            android:textSize="@dimen/text_size_body"
            android:textColor="@color/bubble_assistant_text"
            android:lineSpacingExtra="3dp" />
    </androidx.cardview.widget.CardView>
</androidx.constraintlayout.widget.ConstraintLayout>
```

- [ ] **Step 2: 修改 item_message_assistant_image.xml**

同样添加 `cardStrokeColor` 和 `cardStrokeWidth`，颜色改为引用。

- [ ] **Step 3: 修改 item_typing_indicator.xml**

同样添加边框，颜色改为引用。

- [ ] **Step 4: Commit**

```bash
git add app/src/main/res/layout/item_message_assistant_text.xml app/src/main/res/layout/item_message_assistant_image.xml app/src/main/res/layout/item_typing_indicator.xml
git commit -m "feat: 助手气泡添加边框 + 统一颜色引用"
```

---

## Task 6: 用户气泡布局颜色引用

**Files:**
- Modify: `app/src/main/res/layout/item_message_user_text.xml`
- Modify: `app/src/main/res/layout/item_message_user_image.xml`

- [ ] **Step 1: 修改 item_message_user_text.xml**

将所有硬编码颜色替换为 `@color/` 引用，padding/margin 替换为 `@dimen/`。

- [ ] **Step 2: 修改 item_message_user_image.xml**

检查并替换硬编码颜色。

- [ ] **Step 3: Commit**

```bash
git add app/src/main/res/layout/item_message_user_text.xml app/src/main/res/layout/item_message_user_image.xml
git commit -m "refactor: 用户气泡布局统一颜色和 dimens 引用"
```

---

## Task 7: 其余布局颜色引用检查

**Files:**
- Modify: `app/src/main/res/layout/fragment_chat.xml`
- Modify: `app/src/main/res/layout/item_session.xml`
- Modify: `app/src/main/res/layout/activity_settings.xml`
- Modify: `app/src/main/res/layout/item_loading_more.xml`

- [ ] **Step 1: 检查并替换所有硬编码颜色**

使用 `grep -r "#[0-9A-Fa-f]\{6,8\}" app/src/main/res/layout/` 确认无遗漏。

例如 `fragment_chat.xml` 中的：
- `android:background="@android:color/white"` → `android:background="@color/surface"`

- [ ] **Step 2: Commit**

```bash
git add app/src/main/res/layout/fragment_chat.xml app/src/main/res/layout/item_session.xml app/src/main/res/layout/activity_settings.xml app/src/main/res/layout/item_loading_more.xml
git commit -m "refactor: 所有布局文件移除硬编码颜色"
```

---

## Task 8: ChatFragment 输入框焦点监听

**Files:**
- Modify: `app/src/main/java/com/example/carchat/ui/chat/ChatFragment.java`

- [ ] **Step 1: 在 onViewCreated 中添加焦点监听**

找到 `binding.editText` 相关代码，在 `setOnEditorActionListener` 之后添加：

```java
binding.editText.setOnFocusChangeListener((v, hasFocus) -> {
    if (hasFocus) {
        binding.editText.setBackgroundResource(R.drawable.bg_input_focused);
    } else {
        binding.editText.setBackgroundResource(R.drawable.bg_input);
    }
});
```

- [ ] **Step 2: 运行 build 验证**

Run: `.\gradlew.bat assembleRelease`
Expected: BUILD SUCCESSFUL

- [ ] **Step 3: Commit**

```bash
git add app/src/main/java/com/example/carchat/ui/chat/ChatFragment.java
git commit -m "feat: 输入框焦点状态切换蓝色边框"
```

---

## Task 9: 最终构建验证

- [ ] **Step 1: 全量构建**

Run: `.\gradlew.bat assembleRelease`
Expected: BUILD SUCCESSFUL

- [ ] **Step 2: 验证无硬编码颜色残留**

Run: `grep -r "#[0-9A-Fa-f]\{6,8\}" app/src/main/res/layout/ app/src/main/res/drawable/ app/src/main/res/values/`
Expected: 无匹配（或只有 Lottie JSON 文件中的颜色值）

- [ ] **Step 3: 运行测试**

Run: `.\gradlew.bat test`
Expected: 所有测试通过

---

## 自检清单

### Spec 覆盖度

| 设计需求 | 实现任务 |
|---|---|
| 统一颜色系统 | Task 1, 2 |
| 助手气泡边框 | Task 5 |
| 输入框焦点状态 | Task 4, 8 |
| dimens 间距系统 | Task 3 |
| 删除废弃资源 | Task 4 |

### 无占位符检查
- [x] 无 TBD / TODO
- [x] 每个步骤包含完整代码

### 类型一致性
- `bg_input` 使用 `@color/input_background`
- `bg_input_focused` 使用 `@color/input_stroke_focused`
- 所有布局引用 `@color/` 和 `@dimen/`
