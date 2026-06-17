package com.example.carchat.ui.chat

import android.content.Context
import androidx.lifecycle.LiveData
import androidx.lifecycle.MutableLiveData
import androidx.lifecycle.ViewModel
import com.example.carchat.data.local.ApiKeyManager
import com.example.carchat.data.repository.ChatRepository
import com.example.carchat.domain.model.Message
import com.example.carchat.domain.model.Session
import com.example.carchat.domain.model.ToolCall
import com.example.carchat.domain.model.ToolCallDecision
import com.example.carchat.domain.model.VehicleState
import com.example.carchat.domain.usecase.DeleteSessionUseCase
import com.example.carchat.domain.usecase.FunctionCallUseCase
import com.example.carchat.domain.usecase.GetSessionsUseCase
import com.example.carchat.domain.usecase.SendMessageUseCase
import com.example.carchat.ui.common.VideoSearchHelper
import dagger.hilt.android.lifecycle.HiltViewModel
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.UUID
import java.util.function.Consumer
import javax.inject.Inject

@HiltViewModel
class ChatViewModel @Inject constructor(
    private val sendMessageUseCase: SendMessageUseCase,
    private val functionCallUseCase: FunctionCallUseCase,
    private val getSessionsUseCase: GetSessionsUseCase,
    private val deleteSessionUseCase: DeleteSessionUseCase,
    private val chatRepository: ChatRepository,
    @ApplicationContext private val appContext: Context?,
    private val vehicleState: VehicleState,
) : ViewModel() {

    constructor(
        sendMessageUseCase: SendMessageUseCase,
        functionCallUseCase: FunctionCallUseCase,
        getSessionsUseCase: GetSessionsUseCase,
        deleteSessionUseCase: DeleteSessionUseCase,
        chatRepository: ChatRepository,
        vehicleState: VehicleState,
    ) : this(
        sendMessageUseCase,
        functionCallUseCase,
        getSessionsUseCase,
        deleteSessionUseCase,
        chatRepository,
        null,
        vehicleState,
    )

    private val messages = MutableLiveData<List<Message>>(ArrayList())
    private val isLoading = MutableLiveData(false)
    private val error = MutableLiveData<String?>(null)
    private val currentSessionId = MutableLiveData<String?>(null)
    private val currentSessionTitle = MutableLiveData<String?>(null)
    private val loadingMore = MutableLiveData(false)
    private val mLastAssistantText = MutableLiveData<String?>(null)

    private var webSearchEnabled = false
    private var lastSentText: String? = null
    private var currentPage = 0
    private var hasMoreMessages = false
    private var isLoadingMore = false
    private val sessionLastResponseIds = HashMap<String, String>()
    private var pendingReasoning: Message? = null

    fun getMessages(): LiveData<List<Message>> = messages

    fun addVideoSearchMessage(userText: String?, keyword: String?) {
        val sid = currentSessionId.value
        if (sid == null || userText.isNullOrBlank()) return
        if (isLoading.value == true) return

        val current = ArrayList(messages.value.orEmpty())
        val trimmed = userText.trim()
        val userCreatedAt = System.currentTimeMillis()
        val userMsg = Message(UUID.randomUUID().toString(), sid, "user", "text", trimmed, null, userCreatedAt)
        current.add(userMsg)
        chatRepository.saveMessageSync(userMsg)

        val textReply = Message(
            UUID.randomUUID().toString(),
            sid,
            "assistant",
            "text",
            VIDEO_SEARCH_REPLY_TEXT,
            null,
            userCreatedAt + 1,
        )
        current.add(textReply)
        chatRepository.saveMessageSync(textReply)
        mLastAssistantText.value = VIDEO_SEARCH_REPLY_TEXT

        val videoCard = Message(
            UUID.randomUUID().toString(),
            sid,
            "assistant",
            "video_search",
            keyword.orEmpty(),
            null,
            userCreatedAt + 2,
        )
        current.add(videoCard)
        chatRepository.saveMessageSync(videoCard)
        messages.value = current
    }

    private fun injectNaviConfirmIfNeeded(sid: String, afterCreatedAt: Long, beforeNavigationVersion: Int) {
        if (!shouldInjectNaviConfirm(beforeNavigationVersion)) return
        val dest = vehicleState.getDestination()
        val dist = vehicleState.getDistance()
        val eta = vehicleState.getEta()
        if (dest.isNullOrEmpty()) return

        val currentList = ArrayList(messages.value.orEmpty())
        for (i in currentList.indices.reversed()) {
            if (currentList[i].contentType == "navi_confirm") {
                currentList.removeAt(i)
            }
        }
        val content = dest + "|" +
            (dist ?: "") + "|" +
            (eta ?: "") + "|" +
            vehicleState.getLatitude() + "|" +
            vehicleState.getLongitude() + "|" +
            vehicleState.getBattery() + "|" +
            vehicleState.getRange()
        val card = Message(
            UUID.randomUUID().toString(),
            sid,
            "assistant",
            "navi_confirm",
            content,
            null,
            maxOf(System.currentTimeMillis(), afterCreatedAt + 1),
        )
        currentList.add(card)
        chatRepository.saveMessageSync(card)
        messages.value = currentList
    }

    fun shouldInjectNaviConfirm(beforeNavigationVersion: Int): Boolean =
        vehicleState.hasNavi() &&
            vehicleState.hasCoordinates() &&
            vehicleState.getNavigationChangeVersion() > beforeNavigationVersion

    fun getIsLoading(): LiveData<Boolean> = isLoading

    fun getError(): LiveData<String?> = error

    fun getCurrentSessionId(): LiveData<String?> = currentSessionId

    fun getCurrentSessionTitle(): LiveData<String?> = currentSessionTitle

    fun getLoadingMore(): LiveData<Boolean> = loadingMore

    fun getLastAssistantText(): MutableLiveData<String?> = mLastAssistantText

    fun isWebSearchEnabled(): Boolean = webSearchEnabled

    fun setWebSearchEnabled(enabled: Boolean) {
        webSearchEnabled = enabled
    }

    fun getAllSessions(): LiveData<List<Session>> = getSessionsUseCase.execute()

    fun setCurrentSession(sessionId: String?) {
        setCurrentSession(sessionId, null)
    }

    fun setCurrentSession(sessionId: String?, title: String?) {
        currentSessionId.value = sessionId
        currentSessionTitle.value = title
        messages.value = ArrayList()
        currentPage = 0
        hasMoreMessages = false
        isLoadingMore = false
        loadMessagesInternal(0)
        if (sessionId == null) return
        chatRepository.getSessionLastResponseId(sessionId) { lastId ->
            if (lastId != null) {
                sessionLastResponseIds[sessionId] = lastId
            }
        }
    }

    private fun loadMessagesInternal(page: Int) {
        val sid = currentSessionId.value ?: return
        chatRepository.loadMessages(sid, page, PAGE_SIZE) { list, hasMore ->
            hasMoreMessages = hasMore
            if (page == 0) {
                messages.value = list
            } else {
                val current = ArrayList(messages.value.orEmpty())
                current.addAll(0, list)
                messages.value = current
            }
        }
    }

    fun loadMoreMessages() {
        if (isLoadingMore || !hasMoreMessages) return
        isLoadingMore = true
        loadingMore.value = true
        currentPage++
        val sid = currentSessionId.value
        if (sid == null) {
            isLoadingMore = false
            loadingMore.value = false
            return
        }
        chatRepository.loadMessages(sid, currentPage, PAGE_SIZE) { list, hasMore ->
            hasMoreMessages = hasMore
            val current = ArrayList(messages.value.orEmpty())
            current.addAll(0, list)
            messages.value = current
            isLoadingMore = false
            loadingMore.value = false
        }
    }

    fun deleteSession(sessionId: String) {
        deleteSessionUseCase.execute(sessionId)
    }

    fun sendText(text: String?) {
        val keyword = VideoSearchHelper.extractVideoSearchKeyword(text)
        if (keyword != null) {
            addVideoSearchMessage(text, keyword)
            return
        }
        sendMessage(text, "text")
    }

    fun sendImage(dataUrl: String?) {
        sendMessage(dataUrl, "image")
    }

    private fun sendMessage(content: String?, contentType: String) {
        val sid = currentSessionId.value
        if (sid == null || content.isNullOrBlank()) return
        if (isLoading.value == true) return

        val trimmed = content.trim()
        lastSentText = trimmed
        clearPendingReasoning()
        isLoading.value = true
        error.value = null

        val current = ArrayList(messages.value.orEmpty())
        val userMsg = Message(
            UUID.randomUUID().toString(),
            sid,
            "user",
            contentType,
            trimmed,
            null,
            System.currentTimeMillis(),
        )
        current.add(userMsg)
        chatRepository.saveMessageSync(userMsg)
        chatRepository.updateSessionTitle(sid, trimmed)

        val showReasoning = isReasoningDisplayEnabled()
        val typingMsg = Message(
            UUID.randomUUID().toString(),
            sid,
            "assistant",
            if (showReasoning) "text" else "typing",
            "",
            null,
            System.currentTimeMillis(),
        )
        typingMsg.isStreaming = true
        if (showReasoning) {
            typingMsg.startReasoning(System.currentTimeMillis())
        }
        current.add(typingMsg)
        messages.value = current

        val prevRespId = sessionLastResponseIds[sid]
        val beforeNavigationVersion = vehicleState.getNavigationChangeVersion()
        functionCallUseCase.execute(
            sid,
            prevRespId,
            trimmed,
            contentType,
            webSearchEnabled,
            object : FunctionCallUseCase.FunctionCallCallback() {
                override fun onToolPlan(
                    plan: List<ToolCall>,
                    onDecision: Consumer<List<ToolCallDecision>>,
                ) {
                    cancelPendingStreamContent()
                    val currentSid = currentSessionId.value ?: return
                    val planMsg = Message(
                        UUID.randomUUID().toString(),
                        currentSid,
                        "assistant",
                        "tool_plan",
                        "",
                        null,
                        System.currentTimeMillis(),
                    )
                    planMsg.toolCalls = plan
                    val wrappedDecision = Consumer<List<ToolCallDecision>> { decisions ->
                        planMsg.decisionConsumer = null
                        onDecision.accept(decisions)
                    }
                    planMsg.decisionConsumer = wrappedDecision
                    val currentList = ArrayList(messages.value.orEmpty())
                    currentList.add(planMsg)
                    messages.value = currentList
                }

                override fun onReasoningContent(delta: String) {
                    handleReasoningContent(delta)
                }

                override fun onStreamContent(delta: String) {
                    handleStreamContent(delta, sid)
                }

                override fun onComplete(finalMessage: Message) {
                    val currentList = ArrayList(messages.value.orEmpty())
                    var replaced = false
                    for (i in currentList.indices.reversed()) {
                        val msg = currentList[i]
                        if (msg.role == "assistant" && msg.isStreaming) {
                            copyAndFinishReasoning(msg, finalMessage)
                            finalMessage.isStreaming = false
                            currentList[i] = finalMessage
                            replaced = true
                            break
                        }
                    }
                    for (i in currentList.indices.reversed()) {
                        val msg = currentList[i]
                        if (msg.role == "assistant" && (msg.contentType == "typing" || msg.isStreaming)) {
                            currentList.removeAt(i)
                        }
                    }
                    for (i in currentList.indices.reversed()) {
                        val msg = currentList[i]
                        if (msg.contentType == "tool_plan") {
                            msg.decisionConsumer = null
                            break
                        }
                    }
                    if (!replaced && finalMessage.content.isNotEmpty()) {
                        copyAndFinishReasoning(null, finalMessage)
                        finalMessage.isStreaming = false
                        currentList.add(finalMessage)
                    }
                    messages.value = currentList
                    isLoading.value = false
                    if (replaced) {
                        mLastAssistantText.value = finalMessage.content
                    }
                    chatRepository.saveMessageSync(finalMessage)
                    injectNaviConfirmIfNeeded(sid, finalMessage.createdAt, beforeNavigationVersion)
                }

                override fun onError(error: String) {
                    cancelPendingStreamContent()
                    clearPendingReasoning()
                    val currentList = ArrayList(messages.value.orEmpty())
                    var found = false
                    for (i in currentList.indices.reversed()) {
                        val msg = currentList[i]
                        if (msg.role == "assistant" && msg.isStreaming) {
                            msg.isError = true
                            msg.isStreaming = false
                            msg.clearReasoning()
                            msg.content = "[Error: $error]"
                            found = true
                            break
                        }
                    }
                    if (!found) {
                        for (i in currentList.indices.reversed()) {
                            val msg = currentList[i]
                            if (msg.contentType == "tool_plan") {
                                msg.isError = true
                                msg.content = "[Error: $error]"
                                msg.decisionConsumer = null
                                found = true
                                break
                            }
                        }
                    }
                    if (!found) {
                        val errMsg = Message(
                            UUID.randomUUID().toString(),
                            currentSessionId.value.orEmpty(),
                            "assistant",
                            "text",
                            "[Error: $error]",
                            null,
                            System.currentTimeMillis(),
                        )
                        errMsg.isError = true
                        currentList.add(errMsg)
                    }
                    messages.value = currentList
                    this@ChatViewModel.error.value = error
                    isLoading.value = false
                }

                override fun onToolExecutionStarted() {
                    // 保持现有流式内容可见，后续 delta 会继续追加到当前占位消息。
                }

                override fun onResponseId(responseId: String) {
                    val currentSid = currentSessionId.value
                    if (currentSid != null) {
                        sessionLastResponseIds[currentSid] = responseId
                        chatRepository.saveSessionLastResponseId(currentSid, responseId)
                    }
                }

                override fun onVideoSearch(keyword: String) {
                    val currentSid = currentSessionId.value ?: return
                    val currentList = ArrayList(messages.value.orEmpty())
                    var reasoningSource: Message? = null
                    for (i in currentList.indices.reversed()) {
                        val msg = currentList[i]
                        if (msg.contentType == "typing" || msg.isStreaming) {
                            if (reasoningSource == null && msg.isReasoningEnabled) {
                                reasoningSource = msg
                            }
                            currentList.removeAt(i)
                        }
                    }

                    val textReply = Message(
                        UUID.randomUUID().toString(),
                        currentSid,
                        "assistant",
                        "text",
                        VIDEO_SEARCH_REPLY_TEXT,
                        null,
                        System.currentTimeMillis(),
                    )
                    copyAndFinishReasoning(reasoningSource, textReply)
                    currentList.add(textReply)
                    mLastAssistantText.value = VIDEO_SEARCH_REPLY_TEXT

                    val card = Message(
                        UUID.randomUUID().toString(),
                        currentSid,
                        "assistant",
                        "video_search",
                        keyword,
                        null,
                        System.currentTimeMillis(),
                    )
                    currentList.add(card)
                    messages.value = currentList
                    isLoading.value = false
                }
            },
        )
    }

    fun clearError() {
        error.value = null
    }

    @Suppress("unused")
    private fun removeTypingIndicator() {
        val currentList = messages.value ?: return
        val updated = ArrayList(currentList)
        var removed = false
        for (i in updated.indices.reversed()) {
            if (updated[i].contentType == "typing") {
                updated.removeAt(i)
                removed = true
            }
        }
        if (removed) {
            messages.value = updated
        }
    }

    private fun handleStreamContent(delta: String?, sid: String) {
        val currentList = messages.value ?: return

        val updated = ArrayList(currentList)
        var streamingTarget: Message? = null
        var replacedTyping = false
        for (i in updated.indices.reversed()) {
            if (updated[i].contentType == "typing") {
                updated[i].contentType = "text"
                updated[i].content = delta.orEmpty()
                streamingTarget = updated[i]
                replacedTyping = true
                break
            }
        }

        if (!replacedTyping) {
            val last = updated.lastOrNull()
            if (last != null && last.role == "assistant" && last.isStreaming) {
                last.content = last.content + delta.orEmpty()
                streamingTarget = last
            } else {
                val placeholder = Message(
                    UUID.randomUUID().toString(),
                    sid,
                    "assistant",
                    "text",
                    delta.orEmpty(),
                    null,
                    System.currentTimeMillis(),
                )
                placeholder.isStreaming = true
                if (isReasoningDisplayEnabled()) {
                    placeholder.startReasoning(System.currentTimeMillis())
                }
                updated.add(placeholder)
                streamingTarget = placeholder
            }
        }
        applyPendingReasoningToStreaming(streamingTarget)
        messages.value = updated
    }

    private fun handleReasoningContent(delta: String?) {
        val currentList = messages.value ?: return

        val updated = ArrayList(currentList)
        for (i in updated.indices.reversed()) {
            val msg = updated[i]
            if (msg.role == "assistant" && msg.isStreaming) {
                if (!msg.isReasoningEnabled) {
                    msg.startReasoning(System.currentTimeMillis())
                }
                if (msg.contentType == "typing") {
                    msg.contentType = "text"
                }
                msg.appendReasoningContent(delta)
                messages.value = updated
                return
            }
        }
        bufferReasoningContent(delta)
    }

    private fun copyAndFinishReasoning(streamingMsg: Message?, fullMessage: Message?) {
        if (fullMessage == null) return
        val now = System.currentTimeMillis()
        var copied = false
        if (streamingMsg != null && streamingMsg.isReasoningEnabled) {
            val start = if (streamingMsg.reasoningStartTime > 0) streamingMsg.reasoningStartTime else now
            fullMessage.startReasoning(start)
            fullMessage.appendReasoningContent(streamingMsg.reasoningContent)
            copied = true
        }
        val pending = pendingReasoning
        if (hasPendingReasoningContent() && fullMessage.reasoningContent.isNullOrEmpty() && pending != null) {
            val start = if (pending.reasoningStartTime > 0) pending.reasoningStartTime else now
            fullMessage.startReasoning(start)
            fullMessage.appendReasoningContent(pending.reasoningContent)
            copied = true
        }
        if (copied) {
            fullMessage.finishReasoning(now)
            clearPendingReasoning()
        }
    }

    private fun isReasoningDisplayEnabled(): Boolean =
        appContext != null && ApiKeyManager.isReasoningDisplayEnabled(appContext)

    private fun cancelPendingStreamContent() {
        val currentList = messages.value ?: return
        val updated = ArrayList(currentList)
        var removed = false
        for (i in updated.indices.reversed()) {
            val msg = updated[i]
            if (msg.role == "assistant" && (msg.contentType == "typing" || msg.isStreaming)) {
                bufferReasoningFrom(msg)
                updated.removeAt(i)
                removed = true
            }
        }
        if (removed) {
            messages.value = updated
        }
    }

    private fun bufferReasoningContent(delta: String?) {
        if (delta.isNullOrEmpty()) return
        if (pendingReasoning == null) {
            val now = System.currentTimeMillis()
            pendingReasoning = Message(
                UUID.randomUUID().toString(),
                currentSessionId.value.orEmpty(),
                "assistant",
                "text",
                "",
                null,
                now,
            )
            pendingReasoning?.startReasoning(now)
        }
        pendingReasoning?.appendReasoningContent(delta)
    }

    private fun bufferReasoningFrom(source: Message?) {
        if (source == null || !source.isReasoningEnabled) return
        val content = source.reasoningContent
        if (content.isNullOrEmpty()) return
        if (pendingReasoning == null) {
            val start = if (source.reasoningStartTime > 0) source.reasoningStartTime else System.currentTimeMillis()
            pendingReasoning = Message(
                UUID.randomUUID().toString(),
                currentSessionId.value.orEmpty(),
                "assistant",
                "text",
                "",
                null,
                start,
            )
            pendingReasoning?.startReasoning(start)
        }
        pendingReasoning?.appendReasoningContent(content)
    }

    private fun applyPendingReasoningToStreaming(target: Message?) {
        val pending = pendingReasoning
        if (target == null || !hasPendingReasoningContent() || pending == null) return
        val start = if (pending.reasoningStartTime > 0) pending.reasoningStartTime else System.currentTimeMillis()
        if (!target.isReasoningEnabled) {
            target.startReasoning(start)
        }
        target.appendReasoningContent(pending.reasoningContent)
        clearPendingReasoning()
    }

    private fun hasPendingReasoningContent(): Boolean =
        !pendingReasoning?.reasoningContent.isNullOrEmpty()

    private fun clearPendingReasoning() {
        pendingReasoning = null
    }

    fun retryLastMessage() {
        lastSentText?.let { sendText(it) }
    }

    companion object {
        private const val PAGE_SIZE = 20
        private const val VIDEO_SEARCH_REPLY_TEXT = "已为您找到以下视频结果"
    }
}
