# LLM 意图驱动的视频搜索功能

**日期**: 2026-06-03
**状态**: 设计完成，待实现

---

## 1. 背景

当前视频搜索基于 `VideoSearchHelper.extractVideoSearchKeyword()` 做本地关键词匹配，
要求用户输入中同时出现"视频"和搜索动词（搜索/找/查等）。自然语言问句如
"我的车子怎么不制热啊"无法触发。

本需求通过 LLM 流式标记机制，让模型自行判断是否需要视频搜索并输出关键词。

---

## 2. 目标

- 用户用自然语言提问（如车辆故障诊断），LLM 判断更适合视频教学时，
  自动输出 `[VIDEO_SEARCH:关键词]` 标记
- 客户端解析标记后，删除流式文字，替换为视频搜索卡片
- 用户点击卡片跳转抖音搜索
- 不影响现有显性"搜索视频"指令的本地快捷通道
- 主聊天和悬浮窗均支持

---

## 3. 数据流

```
用户输入: "我的车子怎么不制热啊"
  │
  ├─ VideoSearchHelper.extractVideoSearchKeyword()
  │   → 返回 null（不匹配显性指令）→ 继续
  │
  ├─ FunctionCallUseCase.execute()
  │   → 发送系统提示词（含视频搜索规则）
  │   → LLM 流式输出: [VIDEO_SEARCH:暖风不制热]
  │
  ├─ UseCase 层标记缓冲解析
  │   ├─ 首个 delta 以 '[' 开头 → 进入缓冲模式，不转发给 ViewModel
  │   ├─ 拼接 delta 直到匹配完整标记 → 完整后：
  │   │   1. 调用 ArkApiService.cancelCurrentStream() 关闭 SSE
  │   │   2. 调用 callback.onVideoSearch("暖风不制热")
  │   │   3. 清空缓冲
  │   └─ 超 200 字符未闭合 → 放弃匹配，一次性送出缓冲文字走正常流式
  │
  ├─ ViewModel.onVideoSearch(keyword)
  │   ├─ 删除当前 streaming/typing 消息
  │   ├─ 插入 video_search 卡片消息
  │   ├─ isLoading = false, isSending = false
  │   └─ 不触发 TTS
  │
  └─ 用户点击卡片 → VideoSearchHelper.openDouyinSearch()
```

---

## 4. 触发规则（系统提示词追加内容）

插入位置：`FunctionCallUseCase.buildSystemPrompt()` 末尾，车辆状态之后。

```text
【视频搜索规则】
当用户的问题更适合通过短视频教学来解决时（如车辆故障、操作教程、维修技巧），
不要输出任何文字回答，只输出一行标记：
[VIDEO_SEARCH:关键词]

要求：
1. 关键词必须简洁、精准，控制在15个字以内
2. 不要输出"好的"、"帮你搜一下"等任何开场白或解释文字
3. 如果用户的问题是需要文字知识解答的，正常回答即可，不输出标记
```

---

## 5. 组件改动清单

### 5.1 ArkApiService.java

**新增字段**:
```java
private EventSource currentEventSource;
```

**新增方法**:
```java
public void cancelCurrentStream() {
    if (currentEventSource != null) {
        ((okhttp3.sse.RealEventSource) currentEventSource).cancel();
        currentEventSource = null;
    }
}
```

**修改 streamChat()**:
- `factory.newEventSource(...)` 返回值存储到 `currentEventSource`
- `onComplete` / `onFailure` / `onClosed` 中清空 `currentEventSource`

---

### 5.2 FunctionCallCallback 接口

**新增方法**:
```java
default void onVideoSearch(String keyword) {}
```

接口位于 `FunctionCallUseCase` 内部。

---

### 5.3 FunctionCallUseCase.java

**字段**:
```java
// 视频搜索标记缓冲
private final StringBuilder videoSearchBuffer = new StringBuilder();
// 是否进入标记缓冲模式（首个 delta 以 '[' 开头）
private boolean videoSearchMode = false;
```

**修改 execute() → StreamCallback.onStreamContent()**:

```
delta 到达：
  if (!videoSearchMode):
    if (delta startsWith("[")):
      videoSearchMode = true
      videoSearchBuffer.append(delta)
      keyword = tryParseVideoSearch(videoSearchBuffer)
      if (keyword != null):
        提取关键词 → cancelCurrentStream
        → callback.onVideoSearch(keyword) → 返回
      else if (buffer > 200 字符):
        放弃匹配 → callback.onStreamContent(buffer.toString())
        → videoSearchMode = false → 清空buffer
    else:
      callback.onStreamContent(delta)  // 正常流式渲染
  else:
    videoSearchBuffer.append(delta)
    keyword = tryParseVideoSearch(videoSearchBuffer)
    if (keyword != null):
      提取关键词 → cancel → onVideoSearch → 清空 → 返回
    else if (buffer >= 200 字符):
      放弃 → callback.onStreamContent(buffer.toString())
      → videoSearchMode = false → 清空buffer
```

**标记解析方法**（需写中文注释）:
```java
// 从缓冲中提取视频搜索关键词，返回 null 表示未匹配
private String tryParseVideoSearch(String buffer) {
    java.util.regex.Pattern p = Pattern.compile(
        "\\[VIDEO_SEARCH:([^\\]]+)\\]", Pattern.CASE_INSENSITIVE);
    Matcher m = p.matcher(buffer);
    if (m.find()) {
        String keyword = m.group(1).trim();
        if (keyword.isEmpty()) return null;
        if (keyword.length() > 30) keyword = keyword.substring(0, 30);
        return keyword;
    }
    return null;
}
```

**标记缓冲上限**: 200 字符

---

### 5.4 ChatViewModel.java & FloatingChatViewModel.java

**新增 onVideoSearch(String keyword) 实现**（需写中文注释）:

```java
@Override
public void onVideoSearch(String keyword) {
    List<Message> currentList = new ArrayList<>(messages.getValue());
    // 删除 typing 消息
    for (int i = currentList.size() - 1; i >= 0; i--) {
        if ("typing".equals(currentList.get(i).getContentType())) {
            currentList.remove(i);
            break;
        }
    }
    // 插入视频搜索卡片
    Message card = new Message(
        UUID.randomUUID().toString(),
        sessionId, "assistant", "video_search", keyword, null,
        System.currentTimeMillis()
    );
    currentList.add(card);
    messages.setValue(currentList);
    isLoading.setValue(false);
    isSending.set(false);
    // 不触发 TTS
}
```

---

### 5.5 无改动的文件

- `VideoSearchHelper.java` — 保留旧本地关键字逻辑
- `item_message_video_search.xml` — 复用卡片布局
- `ChatRequest.java` — 不改
- `MessageAdapter.java` — `TYPE_VIDEO_SEARCH` 已存在
- `ChatRepository.java` — 不改

---

## 6. 边界与容错

| 场景 | 处理 |
|---|---|
| LLM 先出文字再出标记（首位非'['） | 首位不是 '[' → 不进入缓冲模式，后续不再尝试匹配 |
| 首位 '[' 但不是 VIDEO_SEARCH | 缓冲 200 字符后未匹配到完整标记 → 当普通文本送出 |
| 标记关键词为空 | tryParseVideoSearch 返回 null → 回退为普通文本 |
| 标记关键词 > 30 字 | 截断到 30 字 |
| delta 跨 token 分割标记 | 累积缓冲，不依赖单个 delta 的完整性 |
| SSE 已关闭但 EventSource 为 null | cancelCurrentStream 方法内判空保护 |

---

## 7. 测试

| 测试对象 | 覆盖场景 |
|---|---|
| `FunctionCallUseCase` 标记解析 | 正常匹配、空关键词、大小写、未闭合、超限回退、token 分割 |
| `ChatViewModel.onVideoSearch` | typing 已存在 / 不存在、卡片正确插入 |
| `FloatingChatViewModel.onVideoSearch` | 同上 + isLoading / isSending 重置 |
| `VideoSearchHelper.extractVideoSearchKeyword` | 回归（不改代码，跑一次确认即可） |

---

## 8. 不做什么

- 不在悬浮窗中触发 TTS 播报视频内容
- 不获取或解析抖音视频的实际内容（仅跳转搜索页面）
- 不修改 Message / MessageEntity 数据模型
- 不改动现有的车辆控制工具逻辑
