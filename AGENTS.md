# douBaoChat — AGENTS.md

## 状态

当前仓库为空，尚未初始化。

## 项目方向

从仓库名和上下文推断，本项目与字节跳动 **豆包 (Doubao)** / 火山引擎 **Ark** 平台相关。

## 可用 MCP 工具

本会话已加载 `ark-docs-mcp`，提供以下能力：
- `ark_list_models` / `ark_get_model` — 查询 Ark 模型列表与详情
- `ark_search_docs` / `ark_fetch_doc` — 搜索/获取 Ark 文档
- `ark_get_spec` / `ark_list_apis` — 查询 API 规格
- `ark_search_examples` — 搜索代码示例
- `ark_list_skills` / `ark_get_skill` — Ark Agent 技能

在实现任何 API 调用逻辑前，优先使用 MCP 工具查询最新的模型 ID、端点格式和鉴权方式。
