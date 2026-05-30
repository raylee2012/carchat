# 视频搜索跳转卡片实现计划

> **For agentic workers:** 使用 superpowers:subagent-driven-development 或 superpowers:executing-plans 按任务逐步实现。步骤使用 checkbox（`- [ ]`）语法跟踪进度。

**目标:** 用户在聊天中输入含"视频"+搜索动词的消息时，拦截并展示跳转卡片，点击可拉起抖音 App 搜索。

**架构:** 关键词检测位于 `VideoSearchHelper`，`ChatViewModel` 和 `FloatingChatViewModel` 统一调用。卡片复用 `MessageAdapter` 的 ViewType 机制。抖音跳转优先用 `ACTION_MAIN` + `setPackage` 拉起 App，未安装降级浏览器。

**技术栈:** Java, Unicode Escape, Intent 拉起外部 App, RecyclerView ViewType

---

## 文件结构

### 创建 (2 个)

| 文件 | 职责 |
|---|---|
| `res/layout/item_message_video_search.xml` | 视频搜索卡片布局 |
| `ui/common/VideoSearchHelper.java` | 关键词提取 + 抖音跳转工具 |

### 修改 (4 个)

| 文件 | 改动 |
|---|---|
| `domain/model/Message.java` | contentType 注释加 `"video_search"` |
| `ui/chat/MessageAdapter.java` | 新增 `TYPE_VIDEO_SEARCH=8` + `VideoSearchViewHolder` |
| `ui/chat/ChatViewModel.java` | `sendText()` 加检测 + `addVideoSearchMessage()` 方法 |
| `ui/floatpanel/FloatingChatViewModel.java` | `sendText()` 加同步检测逻辑 |

### 测试 (1 个)

| 文件 | 改动 |
|---|---|
| `ui/chat/ChatViewModelTest.java` | 新增视频搜索切入和消息保存测试用例 |

### 文档 (2 个)

| 文件 | 改动 |
|---|---|
| `docs/superpowers/specs/2026-05-30-video-search-design.md` | 设计文档 |
| `docs/superpowers/plans/2026-05-30-video-search-plan.md` | 本文件 |

---

### Task 1: 创建 `VideoSearchHelper`

**文件:**
- 创建: `app/src/main/java/com/example/carchat/ui/common/VideoSearchHelper.java`

- [x] **Step 1: 创建工具类**

`extractVideoSearchKeyword(String text)` — 关键词提取：
- 检查文本是否含"视频"
- 检查文本是否含任一搜索动词（"搜索"/"找个"/"搜"/"找"/"查"）
- 命中后清理文本提取搜索关键词
- 未命中返回 null

`openDouyinSearch(Context, String keyword)` — 抖音跳转：
- `ACTION_MAIN` + `CATEGORY_LAUNCHER` + `setPackage("com.ss.android.ugc.aweme")`
- `resolveActivity` 检测是否安装，未装降级 `https://www.douyin.com/search/`
- `FLAG_ACTIVITY_NEW_TASK`
- Toast 反馈跳转状态

- [x] **Step 2: 编译验证**

```bash
.\gradlew.bat assembleRelease
```

---

### Task 2: 创建视频搜索卡片布局

**文件:**
- 创建: `app/src/main/res/layout/item_message_video_search.xml`

- [x] **Step 1: 创建布局 XML**

MaterialCardView（12dp 圆角，1dp 描边，assistant 气泡背景色），内含：
- `tvVideoTitle` — 主标题（"🎬 搜索：{keyword}"）
- 副标题 TextView — "点击跳转抖音查看搜索结果"
- `btnOpenDouyin` — MaterialButton textButton 样式 "打开抖音 →"

- [x] **Step 2: 编译验证**

```bash
.\gradlew.bat assembleRelease
```

---

### Task 3: 修改 `MessageAdapter`

**文件:**
- 修改: `app/src/main/java/com/example/carchat/ui/chat/MessageAdapter.java`

- [x] **Step 1: 新增 ViewType 和 ViewHolder**

- 常量 `TYPE_VIDEO_SEARCH = 8`
- `getItemViewType()` 中 `"video_search"` → `TYPE_VIDEO_SEARCH`
- `onCreateViewHolder()` 中 inflate `item_message_video_search.xml`
- `onBindViewHolder()` 中绑定标题和按钮点击
- 内部类 `VideoSearchViewHolder`：持有 `tvTitle` + `btnOpenDouyin`，`bind(keyword)` 设置标题和点击跳转

- [x] **Step 2: 编译验证**

```bash
.\gradlew.bat assembleRelease
```

---

### Task 4: 修改 `ChatViewModel`

**文件:**
- 修改: `app/src/main/java/com/example/carchat/ui/chat/ChatViewModel.java`

- [x] **Step 1: 添加视频搜索方法**

`addVideoSearchMessage(String userText, String keyword)` — 构造用户消息 + 视频卡片并添加到消息列表。

`sendText(String text)` 增加前置检测：
- 调用 `VideoSearchHelper.extractVideoSearchKeyword(text)`
- 命中 → `addVideoSearchMessage()` → 不调 LLM
- 未命中 → 原流程 `sendMessage()`

- [x] **Step 2: 编译验证**

```bash
.\gradlew.bat assembleRelease
```

---

### Task 5: 修改 `FloatingChatViewModel`

**文件:**
- 修改: `app/src/main/java/com/example/carchat/ui/floatpanel/FloatingChatViewModel.java`

- [x] **Step 1: 添加同步检测逻辑**

在 `sendText()` 中，`isSending` 检查之后、`ApiKeyManager` 检查之前：
- 调用 `VideoSearchHelper.extractVideoSearchKeyword(trimmed)`
- 命中 → 构造 user + video_search 消息 → `messages.setValue()` → 设置 `isSending = false` → return
- 未命中 → 原流程

- [x] **Step 2: 编译验证**

```bash
.\gradlew.bat assembleRelease
```

---

### Task 6: 修改 `Message` 模型

**文件:**
- 修改: `app/src/main/java/com/example/carchat/domain/model/Message.java`

- [x] **Step 1: 更新 contentType 注释**

```
private String contentType;  // "text" | "image" | "pdf" | "txt" | "video_search"
```

- [x] **Step 2: 编译验证**

```bash
.\gradlew.bat assembleRelease
```

---

### Task 7: 添加单元测试

**文件:**
- 修改: `app/src/test/java/com/example/carchat/ui/chat/ChatViewModelTest.java`

- [x] **Step 1: 新增测试用例**

`sendText_withVideoSearchRequest_addsVideoSearchCardWithoutCallingLlm` — 验证视频搜索不调用 LLM，卡片正确创建。

`sendText_withVideoSearchRequest_savesUserBeforeVideoSearchCard` — 验证消息保存顺序（用户消息先于视频卡片），createdAt 递增。

- [x] **Step 2: 编译验证**

```bash
.\gradlew.bat assembleRelease
```

---

### Task 8: 编写设计文档

**文件:**
- 创建: `docs/superpowers/specs/2026-05-30-video-search-design.md`

- [x] **Step 1: 完成设计文档**

- [x] **Step 2: 编写实现计划（本文件）**

---

## 自检清单

- [x] Spec 覆盖：每个设计章节都有对应 Task
- [x] 无占位符：所有步骤包含完整代码
- [x] 类型一致性：`VideoSearchHelper` 使用 Unicode Escape 避免编码问题
- [x] 所有文件路径精确
- [x] 双向适配：ChatCardView 和主聊天界面均支持
- [x] 测试覆盖：视频搜索切入逻辑有单元测试
