# 视频搜索跳转功能 - 设计文档

## 概述

用户在聊天中输入视频搜索指令（如"帮我搜索一个补胎视频"），助手回复一个可点击的卡片，点击后唤起抖音 App 搜索对应关键词。

## 数据流

```
用户输入 "搜索补胎视频"
    ↓
ChatViewModel.sendMessage() → 关键词检测命中
    ↓
不发给 LLM，直接构造两条消息：
  1. 用户消息（正常）     contentType="text"
  2. 助手卡片（新增）     contentType="video_search", content="补胎"
    ↓
RecyclerView 显示卡片 → 用户点击 [打开抖音]
    ↓
VideoSearchHelper → snssdk1128://search?keyword=补胎
                    失败降级 → 浏览器打开 douyin.com/search/补胎
```

## 关键词检测规则

消息**同时满足**以下条件则触发视频搜索：
- 包含 `视频` 关键词
- 包含任一搜索动词：`搜索` / `搜` / `找` / `找个` / `查`

示例命中：
- "帮我搜索一个补胎视频" ✓
- "找个换轮胎的视频" ✓
- "查查洗车视频" ✓
- "补胎视频怎么做" ✗（缺少搜索动词）

## 抖音唤起与降级

封装于 `ui/common/VideoSearchHelper.java`：
- 优先：`snssdk1128://search?keyword={keyword}` Scheme
- 降级：`https://www.douyin.com/search/{keyword}` 浏览器打开
- UrlEncode 处理关键词
- Toast 反馈跳转状态

## UI 设计

**新增 ViewType:** `TYPE_VIDEO_SEARCH = 8`

**新增布局:** `item_message_video_search.xml` — 助手风格 MaterialCardView（12dp 圆角，1dp divider 描边，bubble_assistant 背景），包含标题、副标题、[打开抖音 →] MaterialButton。

**MessageAdapter:** 新增 `VideoSearchViewHolder`，bind 时设置标题 `🎬 搜索：{keyword}` 和按钮点击跳转。

**Message 模型:** contentType 新增 `"video_search"`，content 存关键词。

**ChatViewModel:** `sendMessage()` 中在 typing 和 LLM 调用之前插入正则检测，命中则构造 video_search 消息并 return。

## 错误处理

| 场景 | 处理 |
|------|------|
| 未安装抖音 | 降级浏览器打开 |
| 关键词为空 | 走正常 LLM 对话 |
| 抖音 Scheme 失效 | 降级浏览器 |
| startActivity 异常 | Toast 提示 |

## 涉及文件

| 层级 | 文件 | 操作 |
|------|------|------|
| Helper | `ui/common/VideoSearchHelper.java` | 新增 |
| Layout | `res/layout/item_message_video_search.xml` | 新增 |
| Adapter | `ui/chat/MessageAdapter.java` | 新增 TYPE_VIDEO_SEARCH + ViewHolder |
| Model | `domain/model/Message.java` | contentType 注释更新 |
| ViewModel | `ui/chat/ChatViewModel.java` | sendMessage() 加关键词检测 |

## 范围外

- 不涉及真实视频搜索 API
- 不涉及视频播放器（ExoPlayer 等）
- 不涉及封面图获取
- 不修改 FloatingChatViewModel（悬浮面板后续可加）
- 不持久化（video_search 消息仅内存显示）
