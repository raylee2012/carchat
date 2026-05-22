# douBaoChat 本地方法调用（Function Calling）设计文档

**日期**: 2026-05-21
**状态**: 待实现
**作者**: AI Assistant

---

## 1. 需求概述

为现有 `douBaoChat` Android 聊天应用增加**本地方法调用（Function Calling）**能力。用户通过自然语言描述意图，大模型自动推理拆解为多个步骤，并转换为本地方法调用执行。

### 1.1 核心特性

- **混合执行模式**：
  - **静默模式（C）**：简单查询类操作直接执行，用户看不到工具调用过程
  - **显式模式（A）**：多步/敏感操作向用户展示执行计划并等待确认
- **自动多步推理**：模型自主判断是否需要调用工具、调用顺序、参数传递
- **用户拒绝处理**：某一步被拒绝后回传模型，模型重新规划或终止
- **安全兜底**：敏感操作强制显式，不受模型或用户设置影响

### 1.2 与现有架构的关系

本设计是**增量式**的，不重构现有代码：
- `SendMessageUseCase` 将被 `FunctionCallUseCase` 替换（或包装）
- `ChatRequest` / `ChatResponse` 扩展 `tool_calls` 解析
- `MessageAdapter` 新增 `TYPE_TOOL_PLAN`
- `MessageEntity` Room 表新增 3 个字段（需 migration）

---

## 2. 架构设计

### 2.1 新增组件

| 组件 | 职责 | 所在包 |
|------|------|--------|
| `Tool` / `ToolCall` / `ToolResult` | 数据模型 | `domain/model/` |
| `ToolRegistry` | 注册所有本地可用工具（单例） | `data/local/` |
| `ToolExecutor` | 实际执行本地方法 | `domain/usecase/` |
| `FunctionCallUseCase` | **核心编排器**：多轮 API 循环 + 模式决策 | `domain/usecase/` |
| `ParameterFormatter` | 参数格式化（通用模板 + 专用实现） | `domain/usecase/` |

### 2.2 架构图

```
┌─────────────────────────────────────────────────────────────────┐
│                         ChatFragment                             │
│                    (RecyclerView + MessageAdapter)                 │
└─────────────────────────────────────────────────────────────────┘
                              ↑↓
┌─────────────────────────────────────────────────────────────────┐
│                        ChatViewModel                             │
│              (sendMessage → FunctionCallUseCase)                  │
└─────────────────────────────────────────────────────────────────┘
                              ↑↓
┌─────────────────────────────────────────────────────────────────┐
│                    FunctionCallUseCase                           │
│  ┌──────────────┐  ┌──────────────┐  ┌──────────────────────┐  │
│  │ 状态机        │  │ 多轮循环      │  │ 静默/显式决策        │  │
│  │ (IDLE/SENT/  │→ │ (API请求→     │→ │ (sensitivity+        │  │
│  │  STREAMING/   │  │  tool_calls→  │  │  user_setting+       │  │
│  │  WAITING_     │  │  execute→     │  │  model_context)      │  │
│  │  USER_CONFIRM)│  │  result)      │  │                     │  │
│  └──────────────┘  └──────────────┘  └──────────────────────┘  │
└─────────────────────────────────────────────────────────────────┘
                              ↑↓
┌─────────────────────────────────────────────────────────────────┐
│                      ToolRegistry                                │
│  ┌────────────┐  ┌────────────┐  ┌──────────────────────────┐  │
│  │ 工具注册    │  │ JSON Schema │  │ Sensitivity/Mode 配置    │  │
│  │ (name,desc, │  │ 生成        │  │ (LOW/HIGH,               │  │
│  │  executor)  │  │             │  │  SILENT/VISIBLE)         │  │
│  └────────────┘  └────────────┘  └──────────────────────────┘  │
└─────────────────────────────────────────────────────────────────┘
                              ↑↓
┌─────────────────────────────────────────────────────────────────┐
│                      ToolExecutor                                │
│  ┌──────────────┐  ┌──────────────┐  ┌──────────────────────┐  │
│  │ query_settings│  │ vehicle_ac_  │  │ vehicle_window_      │  │
│  │              │  │  control     │  │  control             │  │
│  │              │  │              │  │                      │  │
│  └──────────────┘  └──────────────┘  └──────────────────────┘  │
└─────────────────────────────────────────────────────────────────┘
                              ↑↓
┌─────────────────────────────────────────────────────────────────┐
│                      ArkApiService                               │
│              (POST /api/v3/responses, SSE 流式)                  │
└─────────────────────────────────────────────────────────────────┘
```

---

## 3. 数据模型

### 3.1 新增领域模型

#### Tool

```java
public class Tool {
    private String name;              // 方法标识，如 "vehicle_ac_control"
    private String description;       // 给模型的自然语言描述
    private String parametersSchema;  // JSON Schema 字符串
    private Sensitivity sensitivity;  // LOW | HIGH
    private Mode defaultMode;         // SILENT | VISIBLE
    private String parameterTemplate; // 通用模板（可选，如 "温度{temperature}°C"）
    private ParameterFormatter formatter; // 专用格式化器（template 为 null 时必须提供）
}

public enum Sensitivity { LOW, HIGH }
public enum Mode { SILENT, VISIBLE }
```

#### ToolCall

```java
public class ToolCall {
    private String id;              // API 返回的 call_id
    private String toolName;
    private String argumentsJson;   // 模型生成的参数
    private Status status;          // PENDING | EXECUTING | SUCCESS | ERROR | USER_REJECTED

    public enum Status { PENDING, EXECUTING, SUCCESS, ERROR, USER_REJECTED }
}
```

#### ToolResult

```java
public class ToolResult {
    private String toolCallId;
    private String toolName;
    private Status status;          // SUCCESS | ERROR | USER_REJECTED
    private String content;         // 执行结果或错误信息
}
```

#### ToolCallDecision

```java
public class ToolCallDecision {
    private String toolCallId;
    private Decision decision;      // APPROVED | REJECTED

    public enum Decision { APPROVED, REJECTED }
}
```

### 3.2 Message 模型扩展

现有 `Message` 新增字段：

```java
private String toolCallId;          // 关联 API 的 tool call ID（工具调用消息用）
private List<ToolCall> toolCalls;   // 显式模式下，这条消息附带的多步计划
private String mode;                // "silent" | "visible" | null
private String originalUserText;    // 用于 tool_plan 消息重试
```

`contentType` 新增枚举值：
- `"tool_plan"` — 显式模式下的多步计划卡片

### 3.3 MessageEntity Room 表迁移

`messages` 表新增：
- `tool_call_id` (TEXT)
- `tool_calls_json` (TEXT) — Gson 序列化后的 List<ToolCall>
- `mode` (TEXT)
- `original_user_text` (TEXT)

Migration（版本 1 → 2）：

```java
static final Migration MIGRATION_1_2 = new Migration(1, 2) {
    @Override
    public void migrate(SupportSQLiteDatabase db) {
        db.execSQL("ALTER TABLE messages ADD COLUMN tool_call_id TEXT");
        db.execSQL("ALTER TABLE messages ADD COLUMN tool_calls_json TEXT");
        db.execSQL("ALTER TABLE messages ADD COLUMN mode TEXT");
        db.execSQL("ALTER TABLE messages ADD COLUMN original_user_text TEXT");
    }
};
```

---

## 4. ToolRegistry 与工具注册

### 4.1 ToolRegistry

`ToolRegistry` 是 Hilt 单例，管理所有可向模型暴露的本地方法。

```java
@Singleton
public class ToolRegistry {
    private final Map<String, ToolDefinition> tools = new LinkedHashMap<>();

    public void register(ToolDefinition tool) { ... }
    public List<ToolDefinition> getAllTools() { ... }
    public ToolDefinition getTool(String name) { ... }
    public List<Tool> toApiSchema() { ... } // 转成 Ark API 的 tools JSON
}
```

### 4.2 ToolDefinition

```java
public class ToolDefinition {
    private String name;
    private String description;
    private JsonObject parametersSchema;  // JSON Schema
    private Sensitivity sensitivity;
    private Mode defaultMode;
    private String parameterTemplate;     // 通用模板（可选）
    private ParameterFormatter formatter; // 专用格式化器（可选）
    private ToolExecutor executor;
}
```

### 4.3 ParameterFormatter 接口

```java
public interface ParameterFormatter {
    String format(JsonObject args);
}
```

**混合方案**：
- 80% 简单工具用 `parameterTemplate`（如 `"查询{target}状态"`）
- 20% 复杂工具用 `ParameterFormatter` 实例（如车控涉及多参数组合和条件展示）
- `ToolDefinition` 优先检查 `parameterTemplate`，为 null 时检查 `formatter`

### 4.4 ToolExecutor 接口

```java
public interface ToolExecutor {
    ToolResult execute(String argumentsJson) throws Exception;
}
```

### 4.5 注册方式（Hilt Module）

```java
@Module
@InstallIn(SingletonComponent.class)
public class ToolModule {
    @Provides
    @Singleton
    ToolRegistry provideToolRegistry(
            QuerySettingsExecutor querySettings,
            QueryAcStatusExecutor queryAcStatus,
            VehicleAcControlExecutor vehicleAcControl,
            VehicleWindowControlExecutor vehicleWindowControl,
            ...
    ) {
        ToolRegistry registry = new ToolRegistry();
        // 查询类（LOW, SILENT）
        registry.register(new ToolDefinition(
            "query_settings", "查询应用设置项...", schema, LOW, SILENT,
            "查询设置: {target}", null, querySettings));
        registry.register(new ToolDefinition(
            "query_ac_status", "查询空调当前状态...", schema, LOW, SILENT,
            "空调: {on:开启|关闭}, 温度{temperature}°C, 模式{mode}", null, queryAcStatus));
        // 车控类（HIGH, VISIBLE）
        registry.register(new ToolDefinition(
            "vehicle_ac_control", "控制车辆空调...", schema, HIGH, VISIBLE,
            null, new AcControlFormatter(), vehicleAcControl));
        registry.register(new ToolDefinition(
            "vehicle_window_control", "控制车窗...", schema, HIGH, VISIBLE,
            null, new WindowControlFormatter(), vehicleWindowControl));
        // ...
        return registry;
    }
}
```

### 4.6 内置工具清单

| 工具名 | 敏感度 | 默认模式 | 说明 | 参数示例 |
|--------|--------|----------|------|----------|
| `query_settings` | LOW | SILENT | 查询应用设置项 | `target` |
| `query_ac_status` | LOW | SILENT | 查询空调状态 | — |
| `query_window_status` | LOW | SILENT | 查询车窗状态 | — |
| `query_seat_status` | LOW | SILENT | 查询座椅状态 | — |
| `query_drive_mode_status` | LOW | SILENT | 查询驾驶模式 | — |
| `query_vehicle_status` | LOW | SILENT | 查询车辆综合状态 | — |
| `vehicle_ac_control` | HIGH | VISIBLE | 控制空调 | `on`, `temperature`, `mode`, `fan_speed` |
| `vehicle_window_control` | HIGH | VISIBLE | 控制车窗 | `window`, `action`, `percentage` |
| `vehicle_seat_control` | HIGH | VISIBLE | 控制座椅 | `seat`, `heating`, `ventilation`, `position` |
| `vehicle_drive_mode` | HIGH | VISIBLE | 切换驾驶模式 | `mode` |
| `vehicle_navigation` | HIGH | VISIBLE | 导航 | `destination`, `route_preference` |
| `vehicle_media_control` | HIGH | VISIBLE | 媒体控制 | `action`, `source` |

**所有车控类工具强制 VISIBLE 模式**，不受用户设置影响。

---

## 5. FunctionCallUseCase（核心编排器）

### 5.1 接口定义

```java
public class FunctionCallUseCase {

    private final ArkApiService apiService;
    private final ToolRegistry toolRegistry;

    public void execute(String sessionId, String userText,
                        boolean webSearch,
                        FunctionCallCallback callback);

    public interface FunctionCallCallback {
        void onToolPlan(List<ToolCall> plan, Consumer<List<ToolCallDecision>> onDecision);
        void onStreamContent(String delta);
        void onComplete(Message finalMessage);
        void onError(String error);
    }
}
```

### 5.2 状态机

```
IDLE
  ↓ send request
SENT
  ↓ receive SSE
STREAMING
  ↓ detect tool_calls?
  ├─ 否 → TEXT_RECEIVED → COMPLETED
  ↓ 是
TOOL_CALLS_RECEIVED
  ↓ evaluate mode
  ├─ SILENT → EXECUTING → RESULT_READY → SENT (loop)
  ↓ VISIBLE
WAITING_USER_CONFIRM
  ↓ user decision
EXECUTING → RESULT_READY → SENT (loop)
```

### 5.3 执行循环伪代码

```java
void execute(String sessionId, String userText, boolean webSearch, Callback cb) {
    List<Message> conversation = new ArrayList<>();
    conversation.add(new Message("user", userText));
    int roundCount = 0;

    while (roundCount < MAX_TOOL_ROUNDS) {
        roundCount++;

        ChatRequest request = buildRequest(conversation, webSearch);
        ChatResponse response = apiService.sendSync(request); // 或 SSE 累积

        if (response.hasToolCalls()) {
            List<ToolCall> calls = response.getToolCalls();

            // 判断模式
            boolean hasVisible = calls.stream()
                .anyMatch(c -> toolRegistry.getTool(c.getToolName()).getSensitivity() == HIGH);

            if (hasVisible) {
                // 显式模式：暂停等待用户
                final List<ToolCall> finalCalls = calls;
                cb.onToolPlan(calls, decisions -> {
                    // 用户决策后恢复
                    List<ToolResult> results = executeWithDecisions(finalCalls, decisions);
                    conversation.add(new Message("assistant", null, finalCalls));
                    for (ToolResult r : results) {
                        conversation.add(new Message("tool", r));
                    }
                    // 继续循环（递归或状态机驱动）
                });
                return; // 暂停，等待 callback 恢复
            } else {
                // 静默模式：直接执行
                List<ToolResult> results = executeAll(calls);
                conversation.add(new Message("assistant", null, calls));
                for (ToolResult r : results) {
                    conversation.add(new Message("tool", r));
                }
                // 继续循环
            }
        } else {
            // 纯文本回复
            Message finalMsg = new Message("assistant", response.getContent());
            cb.onComplete(finalMsg);
            return;
        }
    }

    cb.onError("操作过于复杂，请分步描述");
}
```

### 5.4 System Prompt

```
你是一个车载智能助手。你可以调用以下本地功能来帮助用户：

[动态注入 tools schema]

规则：
1. 对于车辆控制类操作（空调、车窗、座椅、驾驶模式、导航、媒体），
   必须向用户展示执行计划并等待确认
2. 对于查询类操作（车辆状态、天气、设置查询），可直接执行
3. 如果某个步骤被用户拒绝，你会收到 status=user_rejected，
   请根据已执行结果重新规划或终止
4. 多步骤任务中，优先并行执行无依赖的步骤
5. 高敏参数（如导航目的地、关闭类操作）请在参数中高亮说明
```

---

## 6. UI 设计

### 6.1 新增 ViewType

```java
private static final int TYPE_TOOL_PLAN = 7;   // 显式模式：多步计划卡片
```

### 6.2 Tool Plan 卡片布局

以消息形式出现在对话列表中（左对齐，浅灰色气泡）：

```
┌─────────────────────────────────────────────┐
│ 🤖 我将为您执行以下操作：                      │
│                                             │
│ ┌─────────────────────────────────────────┐ │
│ │ 🌡️ 车辆空调控制                          │ │
│ │    开启空调，温度24°C，自动模式            │ │
│ │                                [✅ 开关] │ │
│ └─────────────────────────────────────────┘ │
│ ┌─────────────────────────────────────────┐ │
│ │ 🪟 左前车窗控制                          │ │
│ │    降下30%                               │ │
│ │                                [✅ 开关] │ │
│ └─────────────────────────────────────────┘ │
│                                             │
│      [全部允许]  [全部拒绝]                  │
│           [✅ 确认执行]                     │
└─────────────────────────────────────────────┘
```

### 6.3 工具调用状态视觉

每条工具调用在计划卡片内展示状态：

| 状态 | 视觉 |
|------|------|
| PENDING | 灰色，等待用户确认 |
| APPROVED | 蓝色勾选，已确认待执行 |
| EXECUTING | 旋转进度条，正在执行 |
| SUCCESS | 绿色勾选，执行成功 |
| ERROR | 红色叉号 + 错误摘要 |
| USER_REJECTED | 灰色横线划掉，用户已拒绝 |

### 6.4 高敏参数标记

某些参数用 **红色文字** 或 ⚠️ 图标标记：
- `destination`（导航目的地）
- `on: false`（关闭类操作）
- `phone_number`

### 6.5 静默模式 UI

用户看不到任何工具调用过程。`FunctionCallUseCase` 内部循环完成后，只把最终总结文本通过 `onComplete` 交给 `ChatViewModel`，UI 和普通聊天一样。

---

## 7. 数据流与多轮循环时序

### 7.1 静默模式（单步查询）

```
用户: "现在车内多少度？"
  → ChatViewModel.sendMessage()
  → FunctionCallUseCase.execute()
  → ChatRequest(input=[user], tools=[...], stream=true)
  → ArkApiService.sendRequest()
  → SSE 返回 tool_calls: [query_ac_status]
  → 判断 sensitivity=LOW → SILENT
  → ToolExecutor.execute() → "当前车内温度 22°C"
  → ChatRequest(input=[user, assistant(tool_calls), tool(result)])
  → SSE 返回纯文本: "当前车内温度为 22°C，空调已开启。"
  → callback.onComplete(Message)
  → ChatViewModel 更新 messages
  → UI 渲染一条普通助手消息
```

### 7.2 显式模式（多步车控 + 用户拒绝）

```
用户: "打开空调到24度，左前窗降下来"
  → FunctionCallUseCase.execute()
  → ChatRequest(input=[user], tools=[...])
  → SSE 返回 tool_calls: [ac_control, window_control]
  → 判断两条 sensitivity=HIGH → VISIBLE
  → callback.onToolPlan(plan, onDecision)
  → ChatViewModel 添加 contentType="tool_plan" 消息
  → UI 渲染计划卡片
  → 用户确认第1步，拒绝第2步
  → onDecision.accept([APPROVED, REJECTED])
  → FunctionCallUseCase 恢复：
      execute ac_control → SUCCESS
      window_control 标记 USER_REJECTED
  → ChatRequest(input=[user, assistant(tool_calls), tool(result1), tool(result2_rejected)])
  → SSE 返回: "已打开空调24°C。关于车窗，建议开启外循环。"
  → callback.onComplete(Message)
  → UI 更新：tool_plan 变为 "已执行"，新增助手消息
```

### 7.3 ChatRequest 构造格式

Responses API 的 `input` 字段：

```json
[
  {"role": "user", "content": "帮我打开空调到24度..."},
  {"role": "assistant", "content": null, "tool_calls": [
    {"id": "call_xxx", "type": "function", "function": {"name": "vehicle_ac_control", "arguments": "{...}"}}
  ]},
  {"role": "tool", "tool_call_id": "call_xxx", "content": "执行成功..."},
  {"role": "tool", "tool_call_id": "call_yyy", "content": "{\"status\":\"user_rejected\"}"}
]
```

---

## 8. 持久化策略

### 8.1 持久化范围

**只持久化最终呈现给用户的消息**，中间工具调用轮次不存库：

- `contentType = "text"` 的助手总结消息 → **存库**
- `contentType = "tool_plan"` 的消息 → **存库**（保留历史记录和重试能力）
- 内部的 `tool_call` / `tool_result` / 中间 assistant → **不存库**

### 8.2 会话重加载

切换会话后重新加载，用户看到的是：
- 计划卡片（状态可能是 PENDING / SUCCESS / ERROR）
- 最终助手回复

如果 `tool_plan` 状态为 PENDING，提供"重新执行"按钮，使用 `originalUserText` 重新触发。

---

## 9. 错误处理与边界情况

### 9.1 模型不返回 tool_calls（误判）

- 属于模型能力问题，客户端无法强制纠正
- 依赖 System prompt 强化规则和 prompt 调优
- **暂不做自动纠正**（避免增加系统复杂度）

### 9.2 工具执行异常

```java
try {
    result = executor.execute(argumentsJson);
} catch (Exception e) {
    result = new ToolResult(toolCallId, name, Status.ERROR, "执行失败: " + e.getMessage());
}
```

错误信息回传模型，模型在最终回复中自然带过。

### 9.3 API 请求异常

整个循环中断，`callback.onError("网络异常，请稍后重试")`，UI 展示错误气泡。

### 9.4 用户中途退出

- `FunctionCallUseCase` 状态不持久化（内存中）
- 重新打开后，`tool_plan` 消息展示"上次操作未完成"，提供"重新执行"按钮
- 使用 `originalUserText` 字段重试

### 9.5 循环次数上限

```java
private static final int MAX_TOOL_ROUNDS = 5;
```

超过上限后 `callback.onError("操作过于复杂，请分步描述您的需求")`。

### 9.6 用户拒绝后的模型行为

回传的 `tool_result` 包含 `status: user_rejected`，模型自主决定：
- 跳过该步骤继续后续
- 终止整个工具链并解释原因
- 请求用户更多信息

---

## 10. 与现有代码的集成点

### 10.1 替换 SendMessageUseCase

`ChatViewModel` 中的 `sendMessage` 方法改为调用 `FunctionCallUseCase.execute()`：

```java
public void sendMessage(String text, String contentType, boolean webSearch) {
    String sid = currentSessionId.getValue();
    if (sid == null) return;
    isLoading.setValue(true);
    clearError();

    // 添加用户消息到本地列表
    List<Message> current = new ArrayList<>(messages.getValue());
    current.add(userMsg);
    messages.setValue(current);

    // 调用 FunctionCallUseCase（替代 SendMessageUseCase）
    functionCallUseCase.execute(sid, trimmed, contentType, webSearch,
        new FunctionCallUseCase.FunctionCallCallback() {
            @Override
            public void onToolPlan(List<ToolCall> plan, Consumer<List<ToolCallDecision>> onDecision) {
                // 添加 tool_plan 消息，等待用户交互
            }
            @Override
            public void onStreamContent(String delta) {
                // 流式文本更新（最终总结）
                // 复用现有 handleStreamContent 逻辑
            }
            @Override
            public void onComplete(Message finalMessage) {
                // 最终消息存入列表
                // 复用现有 onComplete 逻辑
            }
            @Override
            public void onError(String error) {
                // 复用现有 onError 逻辑
            }
        });
}
```

### 10.2 修改 ChatRequest

`ChatRequest` 新增 `tools` 字段（与现有 `web_search` 的 `tools` 共存）：

```java
public class ChatRequest {
    private String model;
    private String instructions;
    private List<Map<String, Object>> input;
    private List<Tool> tools;        // 合并 web_search + function calling
    private boolean stream;
}
```

### 10.3 修改 ChatResponse

`ChatResponse` 新增 `tool_calls` 解析：

```java
public class ChatResponse {
    // 现有字段...
    private List<ToolCall> toolCalls;  // 新增
}
```

### 10.4 MessageAdapter 扩展

新增 `TYPE_TOOL_PLAN` 的处理：

```java
@Override
public int getItemViewType(int position) {
    // 现有逻辑...
    if ("tool_plan".equals(contentType)) return TYPE_TOOL_PLAN;
    // ...
}

@Override
public RecyclerView.ViewHolder onCreateViewHolder(ViewGroup parent, int viewType) {
    // 现有逻辑...
    case TYPE_TOOL_PLAN:
        return new ToolPlanViewHolder(...);
}
```

---

## 11. 风险与缓解

| 风险 | 影响 | 缓解措施 |
|------|------|----------|
| 模型误判 tool_calls | 用户体验差 | System prompt 调优 + Ark Function Calling 原生支持 |
| 车控执行异常 | 行车安全 | 所有车控工具强制显式 + 参数校验 + 错误回传 |
| 多轮循环性能差 | 响应慢 | 并行执行无依赖步骤 + MAX_TOOL_ROUNDS 限制 |
| Room migration 失败 | 数据丢失 | 测试 migration + 备份策略 |
| 工具注册膨胀 | 维护困难 | Hilt Module 集中管理 + 模块化 ToolExecutor |

---

## 12. 实现优先级

1. **P0**: ToolRegistry + ToolExecutor 框架 + Room migration
2. **P0**: FunctionCallUseCase 核心循环（静默模式优先）
3. **P1**: Tool Plan UI（显式模式）
4. **P1**: 车控工具注册（query_* + vehicle_*）
5. **P2**: 用户设置（工具调用透明度开关）
6. **P2**: 参数格式化器（通用模板 + 专用实现）

---

## 附录 A：JSON Schema 示例

### vehicle_ac_control

```json
{
  "type": "object",
  "properties": {
    "on": {"type": "boolean", "description": "开关状态"},
    "temperature": {"type": "integer", "minimum": 16, "maximum": 30, "description": "目标温度(°C)"},
    "mode": {"type": "string", "enum": ["cooling", "heating", "ventilation", "auto"], "description": "模式"},
    "fan_speed": {"type": "integer", "minimum": 1, "maximum": 7, "description": "风量档位"}
  }
}
```

### vehicle_window_control

```json
{
  "type": "object",
  "properties": {
    "window": {"type": "string", "enum": ["front_left", "front_right", "rear_left", "rear_right", "sunroof"], "description": "车窗位置"},
    "action": {"type": "string", "enum": ["open", "close", "vent"], "description": "动作"},
    "percentage": {"type": "integer", "minimum": 0, "maximum": 100, "description": "开合百分比"}
  }
}
```

### vehicle_navigation

```json
{
  "type": "object",
  "properties": {
    "destination": {"type": "string", "description": "目的地地址或POI名称"},
    "route_preference": {"type": "string", "enum": ["fastest", "shortest", "avoid_toll"], "description": "路线偏好"}
  },
  "required": ["destination"]
}
```

---

*文档结束*
