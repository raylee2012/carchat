# 车机对话助手设计文档

日期：2026-05-14

## 1. 概述

Android 12 车机独立 App，基于 MVVM 架构，使用火山引擎 Ark Responses API 实现多模态对话。支持文字/图片/文件输入、流式输出、Markdown 渲染、联网搜索、本地会话管理。

## 2. 技术栈

| 组件 | 选择 |
|---|---|
| 语言 | Java |
| 架构 | MVVM + Repository |
| UI | XML + ViewBinding |
| 数据库 | Room |
| 网络 | OkHttp + SSE 流 |
| 图片 | Glide |
| Markdown | Markwon |
| DI | Hilt |
| 导航 | Navigation Component |
| 加密 | EncryptedSharedPreferences |

## 3. 架构层次

```
UI (Fragment + ViewModel) → Domain (UseCase) → Data (Repository) → Room / Ark API
```

- **UI 层**: ViewBinding 绑定布局，ViewModel 管理状态，Lifecycle-aware
- **Domain 层**: UseCase 封装业务逻辑
- **Data 层**: Repository 屏蔽数据来源，Room 本地持久化 + Ark API 远程调用

### 异步方案

| 场景 | Java 方案 |
|---|---|
| Room 读 | DAO 方法返回 `LiveData<T>` |
| Room 写 | `void` 或 `ListenableFuture` |
| Ark API 流式 | OkHttp `enqueue()` + callback 累积流内容 |
| ViewModel → UI | `LiveData` + MediatorLiveData 合并 |
| 线程 | `ExecutorService` + `Handler` (主线程) |

## 4. 数据层

### 4.1 Room 实体

```java
@Entity(tableName = "sessions")
public class SessionEntity {
    @PrimaryKey
    @NonNull
    private String id;
    private String title;
    private long createdAt;
    private long updatedAt;

    public SessionEntity() {
        this.id = UUID.randomUUID().toString();
    }

    // getters & setters
}

@Entity(
    tableName = "messages",
    foreignKeys = @ForeignKey(
        entity = SessionEntity.class,
        parentColumns = "id",
        childColumns = "sessionId",
        onDelete = ForeignKey.CASCADE
    ),
    indices = @Index("sessionId")
)
public class MessageEntity {
    @PrimaryKey
    @NonNull
    private String id;
    private String sessionId;
    private String role;         // "user" | "assistant" | "system"
    private String content;
    private String contentType;  // "text" | "image" | "pdf" | "txt"
    private String fileUrl;
    private long createdAt;

    public MessageEntity() {
        this.id = UUID.randomUUID().toString();
    }

    // getters & setters
}
```

### 4.2 Ark API 调用

```
POST https://ark.cn-beijing.volces.com/api/v3/responses
Authorization: Bearer {API_KEY}
Content-Type: application/json

{
  model: "doubao-seed-2-0-mini-260428",
  input: [...messages],
  tools: [{ type: "web_search" }],  // 联网搜索开关
  stream: true
}
```

SSE 流式解析 → 逐 chunk 追加到消息内容。

### 4.3 文件输入

```java
public abstract class FileInput {
    public static class Image extends FileInput {
        private Uri uri;
        private String base64;
        // constructor, getters
    }
    public static class Text extends FileInput {
        private Uri uri;
        private String content;
        // constructor, getters
    }
    public static class Pdf extends FileInput {
        private Uri uri;
        private String text;
        // constructor, getters
    }
    // 预留扩展: Audio, Video 等
}
```

图片以 base64 嵌入请求；txt/pdf 读为文本传入。超长时丢弃最早消息以控制上下文。

## 5. UI 设计

### 5.1 App 入口

启动直接进入对话页（新建或恢复上次活跃会话），左上角入口打开会话列表 Drawer。

### 5.2 对话页布局

```
ActionBar: 会话标题 + 联网搜索开关
─────────────────────────────
  消息气泡列表 (RecyclerView)
  ├ Markdown 渲染文本
  ├ 图片 (Glide 加载 URL)
  └ 文件卡片
─────────────────────────────
[图片] [文件]  输入框  [发送]
```

### 5.3 会话列表

Drawer 侧滑面板，显示历史会话列表 + 新建会话按钮。支持会话删除确认。

### 5.4 车机适配

- Material 主题，适配白天/夜间
- 触摸目标 ≥ 48dp
- 消息列表宽度限制 ~720dp

## 6. 状态管理

```
Idle → Loading → Streaming → Completed
                          → Error (重试)
```

流式输出时底部显示"正在生成..."占位。网络不可用时横幅提示。

## 7. 错误处理

| 场景 | 处理 |
|---|---|
| 网络不可用 | 横幅提示，发送按钮置灰 |
| API 失败 | 气泡显红 + 重试 |
| 文件解析失败 | 输入栏提示 |
| 上下文超长 | 丢弃最早消息 |
| API Key 缺失 | 弹出设置页 |

## 8. API Key 安全

使用 Android `EncryptedSharedPreferences` 存储，HTTPS + 证书 pinning。

## 9. 实施阶段

### Phase 1: 项目脚手架 + 依赖
创建 Android 项目，添加 Room、OkHttp、Glide、Markwon、Hilt、Navigation 依赖

### Phase 2: Room 实体定义
SessionEntity、MessageEntity、AppDatabase

### Phase 3: Room DAO
SessionDao、MessageDao

### Phase 4: Ark API DTO
请求/响应 POJO 类

### Phase 5: Domain 模型 + UseCase 接口
Message、Session、FileInput POJO + UseCase 接口定义

### Phase 6: OkHttp SSE 解析
ArkApiService - OkHttp 请求 + SSE EventSource 流式解析

### Phase 7: ChatRepository
发送消息 → 调 API → 存本地

### Phase 8: SessionRepository
会话 CRUD

### Phase 9: ChatViewModel
消息列表 + 加载状态 + 流式追加管理

### Phase 10: ChatFragment XML 布局
RecyclerView + 底部输入栏（输入框 + 图片/文件/发送按钮）

### Phase 11: ChatFragment 绑定 + MessageAdapter
ViewBinding 绑定 + Adapter 支持多种 ViewType（text/image/file 不同布局）

### Phase 12: Markdown 渲染
Markwon 集成，支持代码块高亮、表格、链接、图片 URL 展示

### Phase 13: 图片消息
Glide 加载远程图片 URL + 本地上传图片 base64 发送

### Phase 14: 文件输入 (txt/pdf)
文件选择器（ActivityResultContract）→ 文本读取 → 文本形式发送

### Phase 15: SessionListFragment
XML 布局 + ViewModel + Adapter + 删除确认

### Phase 16: 导航与会话切换
Navigation Component + Drawer 入口，切换会话加载历史

### Phase 17: 联网搜索开关
ActionBar toggle，控制 tools 参数

### Phase 18: 错误处理 + 重试
网络错误横幅、消息气泡重试按钮、API Key 缺失引导

### Phase 19: API Key 管理
EncryptedSharedPreferences 存储 + 设置界面

### Phase 20: ViewModel 单元测试
Mockito + JUnit 测试 ChatViewModel、SessionListViewModel
