# douBaoChat AGENTS.md

## 状态

MVP 已实现，Material 3 手机风格 UI 已完成（~65 个 Java/XML 文件）。

## 编译验证规则

- **每次提交前或功能完成后**，必须运行 `.\gradlew.bat assembleRelease` 验证编译通过。
- 不要求单元测试通过，只要求 **assembleRelease 构建成功**。
- 若编译失败，修复代码后再提交，不得提交无法编译的代码。
- 无 Android SDK 时，尝试 `sdkmanager "platforms;android-34"` 或使用 `--stacktrace` 诊断。
- **提交代码前必须经过用户确认**，不得自行提交。
- **提交信息必须使用中文**，描述本次提交做了什么。

## UI 设计

手机 Material 3 风格对话助手。

### 整体风格
- 浅色/深色双主题：`values/colors.xml` + `values-night/colors.xml`
- 背景 `#F5F5F5` / 深色 `#121212`，卡片/表面 `#FFFFFF` / `#1E1E1E`
- 无 ActionBar，`Theme.MaterialComponents.DayNight.NoActionBar`

### 顶部工具栏
- Toolbar 高度 `?attr/actionBarSize`，白色/深色背景，底部 1dp 分割线
- 左上角：汉堡菜单（`ic_hamburger`）→ 滑出会话列表 Drawer
- 右上角：`ic_add`（新对话）+ `ic_settings`（设置），always show

### 聊天界面
- 消息列表：RecyclerView，8dp padding，ClipToPadding=false
- **用户气泡**：蓝色 `#007AFF`，右对齐，圆角 12dp，白色文字
- **助手气泡**：浅灰 `#F5F5F5` / 深色 `#2C2C2E`，左对齐，1dp 描边，深色文字
- **打字指示器**：Lottie 3 点弹跳动画，灰色气泡内
- **分页加载**：滚动到顶触发，header 显示 loading indicator

### 底部输入栏
- `ConstraintLayout`，纯平无 elevation，顶部 1dp 分割线
- **图片按钮**：左下角，36dp 圆形，浅灰背景，outline `ic_image` 图标
- **输入框**：中间填充，minHeight 40dp，圆角 24dp，白色/深色背景，1dp 灰色边框，焦点 2dp 蓝色边框，支持多行
- **发送按钮**：右下角，40dp 圆形，蓝色背景，白色 `ic_send` 纸飞机图标，Ripple 涟漪
- 三者底部对齐，视觉基线一致

### 会话列表（Drawer）
- 标题栏「会话列表」+ 分割线
- 每项 64dp 高度，标题 + 时间两行，右端红色删除按钮
- **删除按钮**：36dp 圆形浅灰背景，红色 `ic_delete` 图标，Ripple 反馈

### 设置页
- Toolbar + 返回箭头（`ic_arrow_back`）
- API Key 输入框（圆角背景）
- MaterialButton：保存（蓝色填充，圆角 12dp）+ 清除（文字按钮，红色）

### 图标系统（全部自定义 Material Symbols 风格）
| 图标 | 文件 | 用途 |
|---|---|---|
| 汉堡菜单 | `ic_hamburger.xml` | Drawer 展开 |
| 新对话 | `ic_add.xml` | Toolbar |
| 设置 | `ic_settings.xml` | Toolbar |
| 返回 | `ic_arrow_back.xml` | SettingsActivity |
| 图片 | `ic_image.xml` | 底部图片按钮 |
| 发送 | `ic_send.xml` | 底部发送按钮 |
| 删除 | `ic_delete.xml` | 会话列表删除 |
| 更多 | `ic_more.xml` | 预留（隐藏）|

## 数据流设计

### 消息类型传递（contentType）
`contentType` 必须在全链路中透传，从 ViewModel 一直保存到数据库：

```
ChatViewModel.sendImage(dataUrl)
  → contentType="image"
  → SendMessageUseCase.execute(sid, text, contentType, webSearch, callback)
  → ChatRepository.sendMessage(sid, text, contentType, webSearch, callback)
  → MessageEntity(sessionId, "user", contentType, content, fileUrl)  // 保存到 Room
```

**注意：** `ChatRepository.sendMessage()` 的 `contentType` 参数不可省略或硬编码为 `"text"`，否则图片消息保存到数据库后会丢失类型信息，切换会话重新加载时会显示为 base64 文本而非图片。

## 技术栈

| 组件 | 选择 |
|---|---|
| 语言 | Java |
| 架构 | MVVM + Repository + UseCase |
| UI | XML + ViewBinding |
| 数据库 | Room |
| 网络 | OkHttp + SSE（Responses API） |
| 图片 | Glide |
| Markdown | Markwon |
| DI | Hilt |
| 导航 | Navigation Component + DrawerLayout |
| 加密 | EncryptedSharedPreferences |
| 动画 | Lottie |

## 项目结构

```
app/src/main/java/com/example/carchat/
├── CarChatApp.java              # @HiltAndroidApp
├── data/
│   ├── local/
│   │   ├── ApiKeyManager.java   # EncryptedSharedPreferences
│   │   ├── AppDatabase.java     # Room singleton
│   │   ├── dao/  (SessionDao, MessageDao)
│   │   └── entity/ (SessionEntity, MessageEntity)
│   ├── remote/
│   │   ├── ArkApiService.java   # OkHttp SSE → /api/v3/responses
│   │   └── dto/ (ChatRequest, ChatResponse)
│   └── repository/ (ChatRepository, SessionRepository)
├── domain/
│   ├── model/ (Message, Session, FileInput)
│   └── usecase/ (SendMessage, GetSessions, DeleteSession + impl)
├── di/ (DatabaseModule, RepositoryModule)
└── ui/
    ├── MainActivity.java        # DrawerLayout + NavHostFragment
    ├── chat/ (ChatFragment, ChatViewModel, MessageAdapter)
    ├── sessionlist/ (SessionListFragment, ViewModel, Adapter)
    ├── settings/ (SettingsActivity)
    └── common/ (MarkdownRenderer, FilePickerHelper)
```

## API 格式

- 端点：`POST https://ark.cn-beijing.volces.com/api/v3/responses`
- SSE 流式返回 `response.output_text.delta` 事件，`[DONE]` 结束
- 联网搜索：`tools: [{ type: "web_search" }]`
- **不要切换到 `/chat/completions` 端点 — 用户指定使用 Responses API**

## 颜色系统（统一走 colors.xml）

| Token | 浅色 | 深色 | 用途 |
|---|---|---|---|
| `primary` | `#007AFF` | `#0A84FF` | 主色/发送按钮 |
| `background` | `#F5F5F5` | `#121212` | 页面背景 |
| `surface` | `#FFFFFF` | `#1E1E1E` | 卡片/Toolbar/输入栏 |
| `bubble_user` | `#007AFF` | `#0A84FF` | 用户气泡 |
| `bubble_assistant` | `#F5F5F5` | `#2C2C2E` | 助手气泡 |
| `text_primary` | `#212121` | `#FFFFFF` | 主文字 |
| `text_secondary` | `#757575` | `#8E9E93` | 次要文字 |
| `error` | `#D32F2F` | `#FF453A` | 错误/删除按钮 |
| `divider` | `#E8E8E8` | `#3A3A3C` | 分割线/边框 |

## 可用 MCP 工具

本会话已加载 `ark-docs-mcp`，提供以下能力：
- `ark_list_models` / `ark_get_model` — 查询 Ark 模型列表与详情
- `ark_search_docs` / `ark_fetch_doc` — 搜索/获取 Ark 文档
- `ark_get_spec` / `ark_list_apis` — 查询 API 规格
- `ark_search_examples` — 搜索代码示例
- `ark_list_skills` / `ark_get_skill` — Ark Agent 技能
