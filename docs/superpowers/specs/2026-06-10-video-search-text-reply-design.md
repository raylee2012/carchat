# 视频搜索卡片前增加文本回复 + TTS播报

## 目标

视频搜索结果卡片前增加一段文本回复"已为您找到以下视频结果"，并触发 TTS 语音播报。

## 变更概览

两条视频搜索链路均需修改：

1. **本地关键词匹配**：`ChatViewModel.addVideoSearchMessage()` / `FloatingChatViewModel`
2. **LLM 流式检测**：`ChatViewModel.onVideoSearch` 回调 / `FloatingChatViewModel`

---

## 一、链路1：addVideoSearchMessage（本地关键词匹配）

**当前流程：**
```
用户消息("text") → video_search 卡片
```

**修改后：**
```
用户消息("text") → text 消息("已为您找到以下视频结果") → video_search 卡片
```

改动：
- 在用户消息和 video_search 卡片之间插入一条 `contentType="text"` 的 assistant 消息
- 设置 `mLastAssistantText.setValue("已为您找到以下视频结果")` 触发 TTS

---

## 二、链路2：onVideoSearch 回调（LLM 流式检测）

**当前流程：**
```
删除 streaming 消息 → video_search 卡片
```

**修改后：**
```
删除 streaming 消息 → text 消息("已为您找到以下视频结果") → video_search 卡片
```

改动：
- 在删除 streaming 消息后、插入 video_search 卡片前，插入一条 `contentType="text"` 的 assistant 消息
- 设置 `mLastAssistantText.setValue("已为您找到以下视频结果")` 触发 TTS

---

## 三、涉及文件

| 文件 | 操作 |
|------|------|
| `ChatViewModel.java` | 修改 `addVideoSearchMessage()` 和 `onVideoSearch` 回调 |
| `FloatingChatViewModel.java` | 同样修改（浮窗聊天复用同样逻辑） |

---

## 四、不变部分

- 视频搜索卡片 UI 不变
- TTS 播报机制不变（通过 `mLastAssistantText` LiveData 驱动）
- 消息存储不变
