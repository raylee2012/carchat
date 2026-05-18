# 图片全屏预览设计

## 概述

点击聊天消息列表中的图片，使用全屏 Activity 展示图片，支持双指缩放、沉浸式全屏体验。

## 架构

```
MessageAdapter.OnImageClickListener
  → ChatFragment: startActivity(Intent)
  → ImagePreviewActivity (@AndroidEntryPoint)
    → ImagePreviewViewModel.loadMessage(messageId, sessionId)
      → ChatRepository.getMessageById(messageId)
        → MessageDao.getMessageById(id)
      → ViewModel 暴露 imageUrl LiveData
    → Glide + PhotoView 展示
```

## 新增文件

### ImagePreviewActivity.java
- 路径：`ui/preview/ImagePreviewActivity.java`
- 注解：`@AndroidEntryPoint`
- 功能：全屏展示图片，支持沉浸式、关闭、缩放

### ImagePreviewViewModel.java
- 路径：`ui/preview/ImagePreviewViewModel.java`
- 注解：`@HiltViewModel`
- 功能：接收 messageId + sessionId，从 Repository 读取 Message，暴露 imageUrl

### activity_image_preview.xml
- 路径：`res/layout/activity_image_preview.xml`
- 布局：FrameLayout + PhotoView + CloseButton
- 背景纯黑

### ic_close.xml
- 路径：`res/drawable/ic_close.xml`
- Material Symbols 风格 X 图标，24dp viewport

## 修改文件

### MessageDao.java
- 添加 `getMessageById(String id)` 查询

### ChatRepository.java
- 添加 `getMessageById(String id, Callback<Message>)` 方法
- 异步执行 + 主线程回调

### MessageAdapter.java
- 添加 `OnImageClickListener` 接口，含 `onImageClick(String messageId, String sessionId)`
- 在 ImageViewHolder 绑定监听器

### ChatFragment.java
- 实现 `OnImageClickListener`
- 构建 Intent，传入 messageId + sessionId，启动 ImagePreviewActivity

### app/build.gradle
- 添加 `implementation 'com.github.chrisbanes:PhotoView:2.3.0'`
- repositories 添加 maven { url "https://jitpack.io" }

## UI 设计

### 全屏页面
- 纯黑背景 `#FF000000`
- PhotoView 充满全屏，`match_parent`
- 左上角 X 关闭按钮，36dp 圆形半透黑底，白色 X 图标 + Ripple
- 无状态栏、无导航栏

### 沉浸式
- `WindowInsetsController.hide(statusBars | navigationBars)`
- `BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE`
- 不设 `fitsSystemWindows`

### 交互
- 点击图片任意位置：关闭（finish）
- 点击 X 按钮：关闭
- 双指缩放：由 PhotoView 库提供
- 过渡动：入场 fade_in，退场 fade_out

## 数据流

1. 用户点击图片
2. MessageAdapter 触发 `OnImageClickListener.onImageClick(messageId, sessionId)`
3. ChatFragment 构建 Intent，携带 extra: "messageId", "sessionId"
4. ImagePreviewActivity.onCreate() → ViewModel.loadMessage()
5. ViewModel 通过 ChatRepository.getMessageById() 从 Room 读取
6. 解析出 Message.content (base64 data URI)
7. Glide 加载到 PhotoView

## 错误处理

- 按 messageId 查不到时，使用 sessionId 回退查询最近一条图片消息
- 仍查不到：Toast 提示"图片加载失败"，关闭 Activity

## 注意事项

- minSdk 31，沉浸式直接使用 WindowInsetsController API
- 不做 setDecorFitsSystemWindows(false)，全屏页面无需 adjustResize
- base64 data URI 由 Glide 原生支持
