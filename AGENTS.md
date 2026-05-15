# douBaoChat — AGENTS.md

## 状态

MVP 已实现，52 个 Java/XML 文件。

## 编译验证规则

- **每次提交前或功能完成后**，必须运行 `.\gradlew.bat assembleRelease` 验证编译通过。
- 不要求单元测试通过，只要求 **assembleRelease 构建成功**。
- 若编译失败，修复代码后再提交，不得提交无法编译的代码。
- 无 Android SDK 时，尝试 `sdkmanager "platforms;android-34"` 或使用 `--stacktrace` 诊断。
- **提交代码前必须经过用户确认**，不得自行提交。
- **提交信息必须使用中文**，描述本次提交做了什么。

## UI 设计

- 右上角 Toolbar：`SwitchCompat`（联网搜索开关）+ ⚙️ 设置图标（直接打开 SettingsActivity）
- 右上角菜单（overflow）：无
- 左上角：汉堡菜单图标 → 滑出会话列表 Drawer

Android 12 车机对话助手，MVVM + Hilt + Room + OkHttp SSE，调用火山引擎 Ark Responses API（模型 `doubao-seed-2-0-lite-260428`）。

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

## 可用 MCP 工具

本会话已加载 `ark-docs-mcp`，提供以下能力：
- `ark_list_models` / `ark_get_model` — 查询 Ark 模型列表与详情
- `ark_search_docs` / `ark_fetch_doc` — 搜索/获取 Ark 文档
- `ark_get_spec` / `ark_list_apis` — 查询 API 规格
- `ark_search_examples` — 搜索代码示例
- `ark_list_skills` / `ark_get_skill` — Ark Agent 技能
