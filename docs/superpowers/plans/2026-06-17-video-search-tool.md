# Video Search Tool Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 将视频搜索升级为正式 function tool，使混合指令中可以同时执行车控/导航工具并稳定追加视频搜索卡片。

**Architecture:** 新增 `video_search` 工具定义和执行器，模型可在同一轮工具调用中返回导航、车控和视频搜索。`FunctionCallUseCase` 在工具执行阶段捕获视频搜索关键词，但不立即打断流式回复；待最终回复完成后再调用 `onVideoSearch(keyword)` 追加视频卡片。

**Tech Stack:** Kotlin, Hilt, Gson, OkHttp SSE Responses API, JUnit4/Mockito, Android MVVM.

---

### Task 1: Add video search executor and tool registration

**Files:**
- Create: `app/src/main/java/com/example/carchat/domain/usecase/executors/VideoSearchExecutor.kt`
- Modify: `app/src/main/java/com/example/carchat/di/ToolModule.kt`

- [ ] Add `VideoSearchExecutor` that parses `{ "keyword": "..." }`, normalizes blank values to an error result, and returns a success `ToolResult` for valid keywords.
- [ ] Register `video_search` with schema `{ keyword: string }`, LOW sensitivity and SILENT mode.

### Task 2: Preserve mixed instruction flow

**Files:**
- Modify: `app/src/main/java/com/example/carchat/domain/usecase/FunctionCallUseCase.kt`

- [ ] Add pending video keyword storage reset at `execute()` start.
- [ ] During `handleToolCalls`, detect `video_search` calls, normalize keyword with existing vehicle qualifier rules, store it, and still emit a tool output so model can continue.
- [ ] After final assistant `onComplete(finalMsg)`, dispatch stored video search callbacks after final reply, preserving normal navigation/vehicle control behavior.

### Task 3: Update prompt guidance

**Files:**
- Modify: `app/src/main/java/com/example/carchat/domain/usecase/FunctionCallUseCase.kt`

- [ ] Change video search rules from text marker-only to `video_search` tool-first.
- [ ] Explicitly state mixed instructions should call both operational tools and `video_search` when applicable.
- [ ] Keep legacy `[VIDEO_SEARCH:关键词]` parsing for backward compatibility.

### Task 4: Tests and verification

**Files:**
- Modify: `app/src/test/java/com/example/carchat/ui/chat/ChatViewModelTest.java`
- Modify: `app/src/test/java/com/example/carchat/ui/floatpanel/FloatingChatViewModelTest.java`
- Optionally create/modify use case tests if current constructors support it.

- [ ] Add ViewModel tests that final reply can be completed first, then `onVideoSearch()` appends video text + card without removing final reply.
- [ ] Run targeted tests; if blocked by existing unrelated test compilation errors, record exact blocker.
- [ ] Run `.gradlew.bat assembleRelease` before reporting completion.
