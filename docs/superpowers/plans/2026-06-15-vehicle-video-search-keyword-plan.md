# 车机视频搜索关键词 Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 让车机助手在触发视频搜索时优先由模型推理出车辆相关关键词，并在模型漏掉车辆语境时做轻量兜底，避免搜到家用空调等泛化结果。

**Architecture:** 修改 `FunctionCallUseCase` 的系统提示词，让模型知道视频搜索关键词必须保持车机领域语境。解析 `[VIDEO_SEARCH:关键词]` 后新增一个小型归一化方法，只在用户原话明确是车辆场景、但关键词缺少车辆限定词时补充“汽车”，不做具体故障映射。

**Tech Stack:** Java、JUnit4、Mockito、OkHttp SSE Responses API、Android Gradle assembleRelease。

---

### Task 1: 添加车机语境兜底测试

**Files:**
- Modify: `app/src/test/java/com/example/carchat/domain/usecase/FunctionCallUseCaseTest.java`

- [ ] **Step 1: Write the failing test**

在 `onStreamContentStartsWithBracket_entersVideoSearchBufferMode` 后新增测试：

```java
@Test
public void onVideoSearch_vehicleContext_addsVehicleQualifierWhenKeywordIsGeneric() {
    doAnswer(invocation -> {
        ArkApiService.StreamCallback streamCallback = invocation.getArgument(1);
        streamCallback.onStreamContent("[VIDEO_SEARCH:空调不能制冷排查]");
        streamCallback.onComplete();
        return null;
    }).when(apiService).streamChat(any(ChatRequest.class), any(ArkApiService.StreamCallback.class));

    useCase.execute("session-1", null, "我车子怎么不制冷", "text", false, callback);

    verify(callback).onVideoSearch("汽车空调不能制冷排查");
}
```

- [ ] **Step 2: Run test to verify it fails**

Run:

```powershell
.\gradlew.bat testDebugUnitTest --tests com.example.carchat.domain.usecase.FunctionCallUseCaseTest.onVideoSearch_vehicleContext_addsVehicleQualifierWhenKeywordIsGeneric
```

Expected: FAIL，实际回调仍是 `空调不能制冷排查`。

### Task 2: 实现模型提示和轻量归一化

**Files:**
- Modify: `app/src/main/java/com/example/carchat/domain/usecase/FunctionCallUseCase.java`

- [ ] **Step 1: Add one dispatch helper**

在 `FunctionCallUseCase` 中新增：

```java
private void dispatchVideoSearch(String userText, FunctionCallCallback callback, String keyword) {
    String normalizedKeyword = normalizeVideoSearchKeyword(userText, keyword);
    mainThreadPoster.post(() -> callback.onVideoSearch(normalizedKeyword));
}
```

将三个 `callback.onVideoSearch(...)` 调用改为 `dispatchVideoSearch(text, callback, keyword)`，确保流式命中和 `onComplete` 命中走同一套逻辑。

- [ ] **Step 2: Add keyword normalization**

在 `tryParseVideoSearch` 前新增：

```java
private String normalizeVideoSearchKeyword(String userText, String keyword) {
    if (keyword == null) return null;
    String trimmedKeyword = keyword.trim();
    if (trimmedKeyword.isEmpty()) return trimmedKeyword;
    if (hasVehicleQualifier(trimmedKeyword) || !isVehicleContext(userText)) {
        return limitVideoSearchKeyword(trimmedKeyword);
    }
    return limitVideoSearchKeyword("汽车" + trimmedKeyword);
}

private boolean isVehicleContext(String text) {
    if (text == null) return false;
    return text.contains("车") || text.contains("汽车") || text.contains("车辆") || text.contains("车载");
}

private boolean hasVehicleQualifier(String keyword) {
    return keyword.contains("汽车")
        || keyword.contains("车载")
        || keyword.contains("车辆")
        || keyword.contains("车用")
        || keyword.contains("车内")
        || keyword.contains("车机");
}

private String limitVideoSearchKeyword(String keyword) {
    return keyword.length() > 30 ? keyword.substring(0, 30) : keyword;
}
```

并把 `tryParseVideoSearch` 里的 30 字截断替换为 `limitVideoSearchKeyword(keyword)`。

- [ ] **Step 3: Strengthen system prompt**

在视频搜索规则要求中追加：

```java
sb.append("4. 你是车机助手，车辆故障、车辆功能、车内设备相关问题的关键词必须保留车辆语境，优先使用「汽车」「车载」等限定词\n");
sb.append("5. 例如用户问「我车子怎么不制冷」，输出 [VIDEO_SEARCH:汽车空调不制冷排查]，不要输出家用场景的「空调不能制冷排查」\n");
```

### Task 3: 验证和提交前检查

**Files:**
- Verify: `app/src/main/java/com/example/carchat/domain/usecase/FunctionCallUseCase.java`
- Verify: `app/src/test/java/com/example/carchat/domain/usecase/FunctionCallUseCaseTest.java`
- Verify: `docs/superpowers/plans/2026-06-15-vehicle-video-search-keyword-plan.md`

- [ ] **Step 1: Run targeted unit test**

Run:

```powershell
.\gradlew.bat testDebugUnitTest --tests com.example.carchat.domain.usecase.FunctionCallUseCaseTest.onVideoSearch_vehicleContext_addsVehicleQualifierWhenKeywordIsGeneric
```

Expected: PASS。若项目现有其他单测编译失败，记录失败来源，不把它作为最终门槛。

- [ ] **Step 2: Run encoding and whitespace checks**

Run:

```powershell
node C:\Users\Cornex\.agents\skills\encoding-safety\scripts\check-text-encoding.js app/src/main/java/com/example/carchat/domain/usecase/FunctionCallUseCase.java app/src/test/java/com/example/carchat/domain/usecase/FunctionCallUseCaseTest.java docs/superpowers/plans/2026-06-15-vehicle-video-search-keyword-plan.md
git diff --check
```

Expected: 无真实乱码、无 diff whitespace error。

- [ ] **Step 3: Run release build**

Run:

```powershell
.\gradlew.bat assembleRelease
```

Expected: BUILD SUCCESSFUL。

- [ ] **Step 4: Wait for user confirmation before commit**

提交前必须等用户确认。确认后执行：

```powershell
git add app/src/main/java/com/example/carchat/domain/usecase/FunctionCallUseCase.java app/src/test/java/com/example/carchat/domain/usecase/FunctionCallUseCaseTest.java docs/superpowers/plans/2026-06-15-vehicle-video-search-keyword-plan.md
git commit -m "修复车机视频搜索关键词泛化"
```
