# 回复简洁化实现计划

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** 修改默认系统提示词，消除 AI 回复中的自问自答、重复用户问题和多余解释。

**Architecture:** 单文件改动。修改 `ApiKeyManager.DEFAULT_SYSTEM_PROMPT` 常量值，在现有简洁约束基础上增加"禁止自问自答""禁止重复用户问题""禁止废话"等明确规则。

**Tech Stack:** Java, Android, EncryptedSharedPreferences

---

## 文件结构

| 文件 | 操作 | 职责 |
|---|---|---|
| `app/src/main/java/com/example/carchat/data/local/ApiKeyManager.java` | 修改 | 变更 `DEFAULT_SYSTEM_PROMPT` 常量值 |

---

### Task 1: 修改默认系统提示词

**Files:**
- Modify: `app/src/main/java/com/example/carchat/data/local/ApiKeyManager.java`

- [ ] **Step 1: 修改 DEFAULT_SYSTEM_PROMPT**

找到文件第 13 行：

```java
    private static final String DEFAULT_SYSTEM_PROMPT = "你是一个简洁的助手。回答尽量简短，直击要点，不要多余的解释。能用一句话说清楚就不要用两句话。";
```

替换为：

```java
    private static final String DEFAULT_SYSTEM_PROMPT = "你是一个简洁的助手。回答必须简短、直接、明了。禁止自问自答，禁止添加多余解释，禁止重复用户问题。能用一句话说完就不要用两句。只输出对用户有用的信息，不要废话。";
```

- [ ] **Step 2: 编译验证**

Run: `..\gradlew.bat assembleRelease`
Expected: BUILD SUCCESSFUL

- [ ] **Step 3: 提交**

```bash
git add app/src/main/java/com/example/carchat/data/local/ApiKeyManager.java
git commit -m "feat: 收紧默认系统提示词，禁止自问自答和废话"
```

---

## Self-Review

**1. Spec coverage:** 设计文档要求"修改默认系统提示词"→ Task 1 覆盖。✅
**2. Placeholder scan:** 无 TBD/TODO/"implement later"，每步含完整代码和命令。✅
**3. Type consistency:** 只改常量字符串，无接口/签名变更。✅
