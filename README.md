# CarChat（车机助手）

基于 Ark API 的智能语音车机助手，支持自然语言对话、车辆控制、语音交互、浮窗面板和视频平台联动。

## 功能

- **AI 对话** — 基于 Ark Responses API 的流式 SSE 对话，支持 Markdown 渲染、上下文记忆
- **语音交互** — ASR 语音识别 + TTS 语音合成（讯飞 SparkChain），支持唤醒和实时交互
- **车辆控制** — 自然语言控制空调、座椅、车窗、灯光、氛围灯、天幕、驾驶模式等
- **车辆状态查询** — 查询电量/续航、胎压、车门/车窗/后视镜状态、位置信息等
- **浮窗面板** — 悬浮窗形式的车辆控制中心（动力/门窗/舒适/灯光），支持动态高亮联动
- **视频搜索** — LLM 驱动的视频搜索，支持切换抖音/B站/爱奇艺平台
- **导航联动** — 与高德地图车机版联动，支持导航目的地设置
- **图片支持** — 支持发送图片消息，图片预览
- **联网搜索** — 支持 Ark 联网搜索工具
- **工具计划** — LLM 工具调用计划的可视化展示与交互确认
- **思考过程显示** — 可选的 AI 推理过程展示
- **浅色/深色双主题** — Material 3 DayNight 自动切换

## 技术栈

| 组件 | 选择 |
|---|---|
| 语言 | Kotlin（主要）+ Java（Room 实体层） |
| 架构 | MVVM + Repository + UseCase |
| UI | XML + ViewBinding |
| 数据库 | Room |
| 网络 | OkHttp 4 + SSE |
| 图片加载 | Glide |
| Markdown | Markwon |
| 依赖注入 | Hilt |
| 导航 | Navigation Component + DrawerLayout |
| 加密存储 | EncryptedSharedPreferences |
| 动效 | Lottie |
| 语音 | 讯飞 SparkChain（ASR + TTS） |
| 构建 | Gradle 8.4 + AGP 8.2.0 |

## 项目结构

```
app/src/main/java/com/example/carchat/
├── CarChatApp.kt                 # @HiltAndroidApp 入口
├── data/
│   ├── local/
│   │   ├── ApiKeyManager.kt      # EncryptedSharedPreferences 密钥管理
│   │   ├── AppDatabase.java      # Room 数据库
│   │   ├── dao/                   # SessionDao, MessageDao
│   │   ├── entity/               # SessionEntity, MessageEntity
│   │   ├── LocationProvider.kt   # 位置提供者
│   │   ├── ReplyStylePromptBuilder.kt  # 回复风格提示词构建
│   │   └── ToolRegistry.kt       # 工具注册中心
│   ├── remote/
│   │   ├── ArkApiService.kt      # Ark Responses API（OkHttp SSE）
│   │   ├── AmapApiService.kt     # 高德地图 API
│   │   └── dto/                  # ChatRequest, ChatResponse
│   └── repository/               # ChatRepository, SessionRepository
├── domain/
│   ├── model/                    # Message, Session, VehicleState, Tool 等
│   └── usecase/                  # 用例 + 工具执行器
│       └── executors/            # AC/灯光/座椅/车窗/导航/音乐/视频 等执行器
├── di/                           # Hilt 模块（DatabaseModule, RepositoryModule, ToolModule）
└── ui/
    ├── MainActivity.kt           # DrawerLayout + NavHostFragment
    ├── chat/                     # ChatFragment, ChatViewModel, MessageAdapter
    ├── sessionlist/              # SessionListFragment（会话列表 Drawer）
    ├── settings/                 # SettingsActivity（API Key、提示词、偏好设置）
    ├── preview/                  # ImagePreviewActivity（图片预览）
    ├── floatpanel/               # 悬浮窗（车辆控制面板 + 聊天浮窗）
    └── common/                   # MarkdownRenderer, FilePickerHelper, VideoSearchHelper 等
```

## 开发环境

- **Android Studio** Hedgehog 或更高
- **JDK 17**
- **Android SDK 34**（最低支持 Android 12 / API 31）
- **Gradle 8.4**

## 构建

```bash
# 编译 Release 版本
./gradlew assembleRelease

# 编译 Debug 版本
./gradlew assembleDebug
```

> 国内环境默认使用阿里云 Maven 镜像，如遇依赖问题请检查 `settings.gradle.kts` 中的仓库配置。

## 配置

在应用设置页中配置：

- **API Key** — 火山引擎 Ark API 密钥，加密存储于 EncryptedSharedPreferences（[火山引擎 Ark 平台](https://console.volcengine.com/ark/)）
- **系统提示词** — 自定义 AI 助手的角色和行为
- **回复风格** — 普通 / 幽默
- **思考过程显示** — 是否展示 AI 推理过程
- **工具透明度** — 智能判断 / 始终静默 / 始终显式
- **视频搜索平台** — 抖音 / B站 / 爱奇艺
- **高德地图 Key** — Web 服务端 Key，用于导航和位置查询（[高德开放平台](https://lbs.amap.com/)）

## 权限说明

| 权限 | 用途 |
|---|---|
| INTERNET | 网络通信 |
| RECORD_AUDIO | 语音输入 |
| SYSTEM_ALERT_WINDOW | 悬浮窗面板 |
| ACCESS_FINE_LOCATION | 位置查询与导航 |
| POST_NOTIFICATIONS | 前台服务通知 |
| FOREGROUND_SERVICE | 语音前台服务 |

## License

Private project.
