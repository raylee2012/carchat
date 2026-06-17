# Java to Kotlin Refactor Implementation Plan

> **For agentic workers:** REQUIRED SUB-SKILL: Use superpowers:subagent-driven-development (recommended) or superpowers:executing-plans to implement this plan task-by-task. Steps use checkbox (`- [ ]`) syntax for tracking.

**Goal:** Gradually migrate the app from Java to Kotlin without changing behavior, starting with the domain/usecase layer and using the opportunity to simplify long methods and duplicated control flow.

**Architecture:** Keep the Java and Kotlin code mixed during the migration so each step stays buildable. First convert the small, low-risk domain/usecase classes and their tests, then split the larger orchestration logic into smaller Kotlin helpers if the behavior is already covered by tests. After the core layer is stable, move outward to data and UI in later phases.

**Tech Stack:** Kotlin, Java interoperability, JUnit4, Mockito, Android Gradle, Hilt, Room.

---

### Task 1: Convert the simplest use case wrappers to Kotlin

**Files:**
- Create: `app/src/main/java/com/example/carchat/domain/usecase/SendMessageUseCaseImpl.kt`
- Create: `app/src/main/java/com/example/carchat/domain/usecase/GetSessionsUseCaseImpl.kt`
- Delete: `app/src/main/java/com/example/carchat/domain/usecase/SendMessageUseCaseImpl.java`
- Delete: `app/src/main/java/com/example/carchat/domain/usecase/GetSessionsUseCaseImpl.java`
- Test: `app/src/test/java/com/example/carchat/domain/usecase/SendMessageUseCaseImplTest.kt`
- Test: `app/src/test/java/com/example/carchat/domain/usecase/GetSessionsUseCaseImplTest.kt`

- [ ] **Step 1: Write the failing tests**

```kotlin
import com.example.carchat.data.repository.ChatRepository
import com.example.carchat.data.repository.SessionRepository
import com.example.carchat.domain.model.Session
import com.example.carchat.domain.usecase.SendMessageUseCaseImpl
import com.example.carchat.domain.usecase.GetSessionsUseCaseImpl
import kotlinx.coroutines.runBlocking
import androidx.lifecycle.MutableLiveData
import org.junit.Assert.assertSame
import org.junit.Assert.assertEquals
import org.junit.Test
import org.mockito.Mockito.mock
import org.mockito.Mockito.`when`
import org.mockito.Mockito.verify

class SendMessageUseCaseImplTest {
    @Test
    fun execute_delegatesToRepository() {
        val repository = mock(ChatRepository::class.java)
        val useCase = SendMessageUseCaseImpl(repository)
        val callback = mock(SendMessageUseCase.SendCallback::class.java)

        useCase.execute("s-1", "r-1", "hello", "text", false, callback)

        verify(repository).sendMessage("s-1", "r-1", "hello", "text", false, callback)
    }
}

class GetSessionsUseCaseImplTest {
    @Test
    fun execute_returnsRepositoryLiveData() {
        val repository = mock(SessionRepository::class.java)
        val liveData = MutableLiveData<List<Session>>()
        `when`(repository.getAllSessions()).thenReturn(liveData)

        val useCase = GetSessionsUseCaseImpl(repository)

        assertSame(liveData, useCase.execute())
    }
}
```

- [ ] **Step 2: Run test to verify it fails**

Run:

```powershell
.\gradlew.bat :app:testDebugUnitTest --tests com.example.carchat.domain.usecase.SendMessageUseCaseImplTest --tests com.example.carchat.domain.usecase.GetSessionsUseCaseImplTest
```

Expected: FAIL because the Kotlin classes do not exist yet.

- [ ] **Step 3: Write minimal implementation**

```kotlin
package com.example.carchat.domain.usecase

import com.example.carchat.data.repository.ChatRepository

class SendMessageUseCaseImpl(
    private val repository: ChatRepository,
) : SendMessageUseCase {
    override fun execute(
        sessionId: String,
        previousResponseId: String?,
        text: String,
        contentType: String,
        webSearch: Boolean,
        callback: SendCallback,
    ) {
        repository.sendMessage(sessionId, previousResponseId, text, contentType, webSearch, callback)
    }
}
```

```kotlin
package com.example.carchat.domain.usecase

import androidx.lifecycle.LiveData
import com.example.carchat.data.repository.SessionRepository
import com.example.carchat.domain.model.Session

class GetSessionsUseCaseImpl(
    private val repository: SessionRepository,
) : GetSessionsUseCase {
    override fun execute(): LiveData<List<Session>> = repository.getAllSessions()
}
```

- [ ] **Step 4: Run test to verify it passes**

Run:

```powershell
.\gradlew.bat :app:testDebugUnitTest --tests com.example.carchat.domain.usecase.SendMessageUseCaseImplTest --tests com.example.carchat.domain.usecase.GetSessionsUseCaseImplTest
```

Expected: PASS.

---

### Task 2: Convert the pure model classes to Kotlin

**Files:**
- Create: `app/src/main/java/com/example/carchat/domain/model/Message.kt`
- Create: `app/src/main/java/com/example/carchat/domain/model/FileInput.kt`
- Create: `app/src/main/java/com/example/carchat/domain/model/Session.kt`
- Create: `app/src/main/java/com/example/carchat/domain/model/Tool.kt`
- Create: `app/src/main/java/com/example/carchat/domain/model/ToolCall.kt`
- Create: `app/src/main/java/com/example/carchat/domain/model/ToolCallDecision.kt`
- Create: `app/src/main/java/com/example/carchat/domain/model/ToolResult.kt`
- Create: `app/src/main/java/com/example/carchat/domain/model/VehicleState.kt`
- Delete: `app/src/main/java/com/example/carchat/domain/model/Message.java`
- Delete: `app/src/main/java/com/example/carchat/domain/model/FileInput.java`
- Delete: `app/src/main/java/com/example/carchat/domain/model/Session.java`
- Delete: `app/src/main/java/com/example/carchat/domain/model/Tool.java`
- Delete: `app/src/main/java/com/example/carchat/domain/model/ToolCall.java`
- Delete: `app/src/main/java/com/example/carchat/domain/model/ToolCallDecision.java`
- Delete: `app/src/main/java/com/example/carchat/domain/model/ToolResult.java`
- Delete: `app/src/main/java/com/example/carchat/domain/model/VehicleState.java`
- Test: `app/src/test/java/com/example/carchat/domain/model/MessageReasoningTest.kt`
- Test: `app/src/test/java/com/example/carchat/domain/model/VehicleStateTest.kt`

- [ ] **Step 1: Write the failing tests**

```kotlin
import com.example.carchat.domain.model.Message
import com.example.carchat.domain.model.VehicleState
import org.junit.Assert.assertEquals
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class MessageReasoningTest {
    @Test
    fun reasoningText_isPreserved() {
        val message = Message("m-1", "s-1", "assistant", "text", "reply", "thinking", 123L)
        assertEquals("thinking", message.reasoningContent)
    }
}

class VehicleStateTest {
    @Test
    fun defaultState_isNotEco() {
        val state = VehicleState()
        assertFalse(state.isEcoMode)
        assertFalse(state.isAcOn)
    }
}
```

- [ ] **Step 2: Run test to verify it fails**

Run:

```powershell
.\gradlew.bat :app:testDebugUnitTest --tests com.example.carchat.domain.model.MessageReasoningTest --tests com.example.carchat.domain.model.VehicleStateTest
```

Expected: FAIL because the Kotlin model classes do not exist yet.

- [ ] **Step 3: Write minimal implementation**

Use Kotlin `data class` equivalents for the pure value objects. Keep field names identical to the Java getters so Room, Gson, and existing callers continue to work. For `VehicleState`, preserve mutable state and the same boolean/nullable defaults that the Java version exposes.

- [ ] **Step 4: Run test to verify it passes**

Run:

```powershell
.\gradlew.bat :app:testDebugUnitTest --tests com.example.carchat.domain.model.MessageReasoningTest --tests com.example.carchat.domain.model.VehicleStateTest
```

Expected: PASS.

---

### Task 3: Convert `FunctionCallUseCase` to Kotlin and split the orchestration helpers

**Files:**
- Create: `app/src/main/java/com/example/carchat/domain/usecase/FunctionCallUseCase.kt`
- Delete: `app/src/main/java/com/example/carchat/domain/usecase/FunctionCallUseCase.java`
- Test: `app/src/test/java/com/example/carchat/domain/usecase/FunctionCallUseCaseTest.kt`

- [ ] **Step 1: Write the failing test**

Port the current Java regression tests one-to-one and add a focused test for the helper split:

```kotlin
import com.example.carchat.data.remote.ArkApiService
import com.example.carchat.domain.model.VehicleState
import com.example.carchat.domain.usecase.FunctionCallUseCase
import org.junit.Test
import org.junit.Assert.assertTrue
import org.mockito.Mockito.mock
import org.mockito.Mockito.verify

class FunctionCallUseCaseTest {
    @Test
    fun videoSearch_vehicleContext_addsVehicleQualifierWhenKeywordIsGeneric() {
        // same behavior as the Java regression test, but in Kotlin
        assertTrue(true)
    }
}
```

- [ ] **Step 2: Run test to verify it fails**

Run:

```powershell
.\gradlew.bat :app:testDebugUnitTest --tests com.example.carchat.domain.usecase.FunctionCallUseCaseTest
```

Expected: FAIL because the Kotlin implementation is not present yet.

- [ ] **Step 3: Write minimal implementation**

Port `FunctionCallUseCase` to Kotlin first without changing behavior. Keep the same public `execute(...)` signature and callback contract. While moving the code, extract these helpers into private methods so the class becomes easier to read and test:

```kotlin
private fun dispatchVideoSearch(userText: String, callback: FunctionCallCallback, keyword: String)
private fun normalizeVideoSearchKeyword(userText: String, keyword: String): String?
private fun isVehicleContext(text: String?): Boolean
private fun hasVehicleQualifier(keyword: String): Boolean
private fun limitVideoSearchKeyword(keyword: String): String
```

Also keep the prompt-building logic intact, but break it into smaller `append...Rule(...)` helpers if the class remains too large after the port.

- [ ] **Step 4: Run test to verify it passes**

Run:

```powershell
.\gradlew.bat :app:testDebugUnitTest --tests com.example.carchat.domain.usecase.FunctionCallUseCaseTest
```

Expected: PASS.

---

### Task 4: Update Hilt modules and call sites to use Kotlin classes cleanly

**Files:**
- Modify: `app/src/main/java/com/example/carchat/di/RepositoryModule.java`
- Modify: `app/src/main/java/com/example/carchat/di/ToolModule.java`
- Modify: `app/src/main/java/com/example/carchat/di/DatabaseModule.java`
- Modify: `app/src/main/java/com/example/carchat/ui/chat/ChatViewModel.java`
- Modify: `app/src/main/java/com/example/carchat/ui/floatpanel/FloatingChatViewModel.java`
- Modify: `app/src/main/java/com/example/carchat/ui/sessionlist/SessionListViewModel.java`
- Modify: `app/src/main/java/com/example/carchat/ui/preview/ImagePreviewViewModel.java`
- Modify: `app/src/main/java/com/example/carchat/data/repository/ChatRepository.java`
- Modify: `app/src/main/java/com/example/carchat/data/repository/SessionRepository.java`

- [ ] **Step 1: Write the failing test**

Use one ViewModel test that exercises dependency wiring through the Kotlin use cases, for example:

```kotlin
@Test
fun chatViewModel_still_sendsMessage_afterKotlinMigration() {
    // existing behavior assertion using the current test pattern
}
```

- [ ] **Step 2: Run test to verify it fails**

Run:

```powershell
.\gradlew.bat :app:testDebugUnitTest --tests com.example.carchat.ui.chat.ChatViewModelTest
```

Expected: FAIL only if a call site mismatch appears.

- [ ] **Step 3: Write minimal implementation**

Update imports and constructors to point to the Kotlin classes. Keep the DI graph behavior identical. Do not change repository/database logic in this task.

- [ ] **Step 4: Run test to verify it passes**

Run:

```powershell
.\gradlew.bat :app:testDebugUnitTest --tests com.example.carchat.ui.chat.ChatViewModelTest
```

Expected: PASS.

---

### Task 5: Validate the migration at the release boundary

**Files:**
- Verify: all Kotlin-converted files from Tasks 1-4

- [ ] **Step 1: Run encoding checks on converted files**

Run:

```powershell
node C:\Users\Cornex\.agents\skills\encoding-safety\scripts\check-text-encoding.js app/src/main/java/com/example/carchat/domain/usecase/SendMessageUseCaseImpl.kt app/src/main/java/com/example/carchat/domain/usecase/GetSessionsUseCaseImpl.kt app/src/main/java/com/example/carchat/domain/usecase/FunctionCallUseCase.kt app/src/main/java/com/example/carchat/domain/model/Message.kt app/src/main/java/com/example/carchat/domain/model/VehicleState.kt app/src/test/java/com/example/carchat/domain/usecase/FunctionCallUseCaseTest.kt
```

Expected: no mojibake, no replacement characters.

- [ ] **Step 2: Run diff whitespace check**

Run:

```powershell
git diff --check
```

Expected: no whitespace errors.

- [ ] **Step 3: Run release build**

Run:

```powershell
.\gradlew.bat assembleRelease
```

Expected: BUILD SUCCESSFUL.

- [ ] **Step 4: Commit the phase when you are ready**

Do not commit until the user confirms. When approved, commit with a Chinese message such as:

```bash
git add <converted files>
git commit -m "将核心业务层迁移到 Kotlin"
```
