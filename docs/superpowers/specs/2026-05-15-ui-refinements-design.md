# 车机助手 UI  refinements 设计文档

**日期**: 2026-05-15
**主题**: 颜色系统统一、消息气泡边框、输入框焦点状态、间距系统规范化

## 背景

当前 UI 存在以下影响视觉品质的问题：
1. **颜色硬编码泛滥**：布局中大量使用 `#007AFF`、`#F5F5F5` 等硬编码色值，与 `colors.xml` 定义不同步
2. **助手气泡边界不清**：`#F5F5F5` 在白色 RecyclerView 背景上对比度不足，用户反馈"左边消息没有气泡"
3. **输入框无焦点反馈**：用户无法直观感知当前输入框是否获得焦点
4. **间距随意**：`4dp`、`8dp`、`10dp`、`12dp` 混用，无统一 rhythm
5. **完全缺失 dimens 系统**：所有尺寸硬编码

## 目标

1. **统一颜色系统**：所有颜色引用 `@color/xxx`，移除布局中所有硬编码色值
2. **助手气泡加边框**：1dp `#E8E8E8` 描边，增强边界感
3. **输入框焦点状态**：获得焦点时显示 2dp 蓝色边框
4. **建立 dimens 间距系统**：以 4dp 为基准（4/8/12/16/24）
5. **删除废弃的 `bg_assistant_bubble.xml`**：已被 CardView 取代

## 设计方案

### 1. 颜色系统

**colors.xml 更新：**

```xml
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

**themes.xml 更新：**

```xml
<style name="Theme.CarChat" parent="Theme.MaterialComponents.DayNight.NoActionBar">
    <item name="colorPrimary">@color/primary</item>
    <item name="colorOnPrimary">@color/on_primary</item>
    <item name="android:colorBackground">@color/background</item>
    <item name="colorSurface">@color/surface</item>
    <item name="colorError">@color/error</item>
</style>
```

### 2. 助手气泡边框

在 `item_message_assistant_text.xml`、`item_message_assistant_image.xml`、`item_typing_indicator.xml` 的 CardView 上添加：

```xml
app:cardStrokeColor="@color/bubble_assistant_stroke"
app:cardStrokeWidth="1dp"
```

### 3. 输入框焦点状态

**新建 `bg_input_focused.xml`：**

```xml
<shape xmlns:android="http://schemas.android.com/apk/res/android">
    <solid android:color="@color/input_background_focused" />
    <stroke android:width="2dp" android:color="@color/input_stroke_focused" />
    <corners android:radius="20dp" />
</shape>
```

**修改 `bg_input.xml` 使用 color resource：**

```xml
<shape xmlns:android="http://schemas.android.com/apk/res/android">
    <solid android:color="@color/input_background" />
    <corners android:radius="20dp" />
</shape>
```

**ChatFragment 添加焦点监听：**

```java
binding.editText.setOnFocusChangeListener((v, hasFocus) -> {
    if (hasFocus) {
        binding.editText.setBackgroundResource(R.drawable.bg_input_focused);
    } else {
        binding.editText.setBackgroundResource(R.drawable.bg_input);
    }
});
```

### 4. dimens 间距系统

**新建 `dimens.xml`：**

```xml
<resources>
    <!-- Spacing -->
    <dimen name="space_4">4dp</dimen>
    <dimen name="space_8">8dp</dimen>
    <dimen name="space_12">12dp</dimen>
    <dimen name="space_16">16dp</dimen>
    <dimen name="space_24">24dp</dimen>
    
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
</resources>
```

### 5. 布局颜色引用更新

| 布局文件 | 变更 |
|---|---|
| `item_message_user_text.xml` | `#007AFF` → `@color/bubble_user`，`#FFFFFF` → `@color/bubble_user_text` |
| `item_message_assistant_text.xml` | `#F5F5F5` → `@color/bubble_assistant`，`#333333` → `@color/bubble_assistant_text`，加 `cardStrokeColor` |
| `item_message_user_image.xml` | 白色背景如有则改为 `@color/surface` |
| `item_message_assistant_image.xml` | `#F5F5F5` → `@color/bubble_assistant`，加 `cardStrokeColor` |
| `item_typing_indicator.xml` | `#F5F5F5` → `@color/bubble_assistant`，加 `cardStrokeColor` |
| `fragment_chat.xml` | 输入栏白色背景 → `@color/surface` |
| `item_session.xml` | 颜色引用检查 |
| `activity_settings.xml` | 颜色引用检查 |

### 6. 删除废弃资源

- `bg_assistant_bubble.xml`：已被 CardView 取代，无引用则删除

## 兼容性

- 全部使用标准 Android 资源系统，minSdk 31 完全支持
- 无新增依赖

## 相关文件

- `app/src/main/res/values/colors.xml`
- `app/src/main/res/values/themes.xml`
- `app/src/main/res/values/dimens.xml`（新建）
- `app/src/main/res/drawable/bg_input.xml`
- `app/src/main/res/drawable/bg_input_focused.xml`（新建）
- `app/src/main/res/drawable/bg_assistant_bubble.xml`（删除）
- `app/src/main/res/layout/item_message_user_text.xml`
- `app/src/main/res/layout/item_message_assistant_text.xml`
- `app/src/main/res/layout/item_message_user_image.xml`
- `app/src/main/res/layout/item_message_assistant_image.xml`
- `app/src/main/res/layout/item_typing_indicator.xml`
- `app/src/main/res/layout/fragment_chat.xml`
- `app/src/main/java/com/example/carchat/ui/chat/ChatFragment.java`
