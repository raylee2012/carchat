package com.example.carchat.ui.floatpanel

import android.content.Context
import androidx.lifecycle.MutableLiveData
import com.cornex.voicekit.VoiceKitManager
import com.example.carchat.data.local.ApiKeyManager
import com.example.carchat.domain.model.Message
import com.example.carchat.domain.model.ToolCall
import com.example.carchat.domain.model.ToolCallDecision
import com.example.carchat.domain.model.VehicleState
import com.example.carchat.domain.usecase.FunctionCallUseCase
import com.example.carchat.ui.common.VideoSearchHelper
import dagger.hilt.android.qualifiers.ApplicationContext
import java.util.UUID
import java.util.concurrent.atomic.AtomicBoolean
import java.util.function.Consumer
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
open class FloatingChatViewModel @Inject constructor(
    @ApplicationContext private val appContext: Context,
    private val functionCallUseCase: FunctionCallUseCase,
    private val vehicleState: VehicleState,
    private val voiceKitManager: VoiceKitManager,
    private val windowOverlayManager: WindowOverlayManager,
) {
    private val messages = MutableLiveData<List<Message>>(ArrayList())
    private val isLoading = MutableLiveData(false)
    private val error = MutableLiveData<String?>(null)

    private var sessionId: String? = null
    private var previousResponseId: String? = null
    private val isSending = AtomicBoolean(false)

    fun getMessages(): MutableLiveData<List<Message>> = messages

    fun getIsLoading(): MutableLiveData<Boolean> = isLoading

    fun getError(): MutableLiveData<String?> = error

    fun init() {
        sessionId = UUID.randomUUID().toString()
        previousResponseId = null
        messages.value = ArrayList()
        error.value = null
        isSending.set(false)
    }

    fun sendText(text: String?) {
        if (text.isNullOrBlank()) return
        if (!isSending.compareAndSet(false, true)) return

        val trimmed = text.trim()
        val videoKeyword = VideoSearchHelper.extractVideoSearchKeyword(trimmed)
        if (videoKeyword != null) {
            sendLocalVideoSearch(trimmed, videoKeyword)
            return
        }

        if (!ApiKeyManager.hasApiKey(appContext)) {
            isSending.set(false)
            error.value = "请先设置 API Key"
            return
        }

        isLoading.value = true
        error.value = null

        if (sessionId == null) init()

        val current = currentMessagesCopy()
        val userMessage = Message(
            UUID.randomUUID().toString(),
            sessionId.orEmpty(),
            "user",
            "text",
            trimmed,
            null,
            System.currentTimeMillis(),
        )
        current.add(userMessage)

        val showReasoning = ApiKeyManager.isReasoningDisplayEnabled(appContext)
        val typingMessage = Message(
            UUID.randomUUID().toString(),
            sessionId.orEmpty(),
            "assistant",
            if (showReasoning) "text" else "typing",
            "",
            null,
            System.currentTimeMillis(),
        )
        typingMessage.isStreaming = true
        if (showReasoning) {
            typingMessage.startReasoning(System.currentTimeMillis())
        }
        current.add(typingMessage)
        messages.value = current

        val beforeNavigationVersion = vehicleState.getNavigationChangeVersion()
        windowOverlayManager.beginAutoShowVehicleChanges()
        functionCallUseCase.execute(
            sessionId.orEmpty(),
            previousResponseId,
            trimmed,
            "text",
            false,
            createCallback(beforeNavigationVersion),
        )
    }

    fun clearError() {
        error.value = null
    }

    fun isBusy(): Boolean = isLoading.value == true

    fun shouldInjectNaviConfirm(beforeNavigationVersion: Int): Boolean =
        vehicleState.hasNavi() &&
            vehicleState.hasCoordinates() &&
            vehicleState.getNavigationChangeVersion() > beforeNavigationVersion

    private fun sendLocalVideoSearch(trimmed: String, videoKeyword: String) {
        if (sessionId == null) init()
        val current = currentMessagesCopy()
        val userCreatedAt = System.currentTimeMillis()
        current.add(
            Message(
                UUID.randomUUID().toString(),
                sessionId.orEmpty(),
                "user",
                "text",
                trimmed,
                null,
                userCreatedAt,
            ),
        )
        current.add(buildVideoSearchTextReply())
        voiceKitManager.tts().startPlay(VIDEO_SEARCH_REPLY)
        current.add(
            Message(
                UUID.randomUUID().toString(),
                sessionId.orEmpty(),
                "assistant",
                "video_search",
                videoKeyword,
                null,
                userCreatedAt + 1,
            ),
        )
        messages.value = current
        isSending.set(false)
    }

    private fun createCallback(beforeNavigationVersion: Int): FunctionCallUseCase.FunctionCallCallback =
        object : FunctionCallUseCase.FunctionCallCallback() {
            override fun onToolPlan(
                plan: List<ToolCall>,
                onDecision: Consumer<List<ToolCallDecision>>,
            ) {
                val currentList = currentMessagesCopy()
                removePendingAssistantMessages(currentList)
                val planMessage = Message(
                    UUID.randomUUID().toString(),
                    sessionId.orEmpty(),
                    "assistant",
                    "tool_plan",
                    "",
                    null,
                    System.currentTimeMillis(),
                )
                planMessage.toolCalls = plan
                planMessage.decisionConsumer = Consumer { decisions ->
                    planMessage.decisionConsumer = null
                    onDecision.accept(decisions)
                }
                currentList.add(planMessage)
                messages.value = currentList
            }

            override fun onReasoningContent(delta: String) {
                val currentList = currentMessagesCopy()
                for (i in currentList.indices.reversed()) {
                    val message = currentList[i]
                    if (message.role == "assistant" && message.isStreaming) {
                        if (!message.isReasoningEnabled) {
                            message.startReasoning(System.currentTimeMillis())
                        }
                        if (message.contentType == "typing") {
                            message.contentType = "text"
                        }
                        message.appendReasoningContent(delta)
                        messages.value = currentList
                        return
                    }
                }
            }

            override fun onStreamContent(delta: String) {
                val currentList = currentMessagesCopy()
                var replaced = false
                for (i in currentList.indices.reversed()) {
                    if (currentList[i].contentType == "typing") {
                        currentList[i].contentType = "text"
                        currentList[i].content = delta
                        replaced = true
                        break
                    }
                }
                if (!replaced) {
                    appendStreamContent(currentList, delta)
                }
                messages.value = currentList
            }

            override fun onComplete(finalMessage: Message) {
                val currentList = currentMessagesCopy()
                var replaced = false
                for (i in currentList.indices.reversed()) {
                    val message = currentList[i]
                    if (message.contentType == "typing" || message.isStreaming) {
                        copyAndFinishReasoning(message, finalMessage)
                        finalMessage.isStreaming = false
                        currentList[i] = finalMessage
                        replaced = true
                        break
                    }
                }
                if (!replaced && finalMessage.content.isNotEmpty()) {
                    finalMessage.isStreaming = false
                    currentList.add(finalMessage)
                }
                messages.value = currentList
                finishSending()
                injectNaviConfirmIfNeeded(finalMessage.createdAt, beforeNavigationVersion)
                val ttsText = finalMessage.content
                if (ttsText.isNotEmpty()) {
                    voiceKitManager.tts().startPlay(ttsText)
                }
            }

            override fun onError(error: String) {
                val currentList = currentMessagesCopy()
                for (i in currentList.indices.reversed()) {
                    val message = currentList[i]
                    if (message.contentType == "typing" || message.isStreaming) {
                        message.isError = true
                        message.isStreaming = false
                        message.clearReasoning()
                        message.content = "[错误: $error]"
                        break
                    }
                }
                messages.value = currentList
                this@FloatingChatViewModel.error.value = error
                finishSending()
            }

            override fun onToolExecutionStarted() {
                // 保持现有流式内容可见，不额外追加 typing 占位。
            }

            override fun onResponseId(responseId: String) {
                previousResponseId = responseId
            }

            override fun onVideoSearch(keyword: String) {
                val currentList = currentMessagesCopy()
                val reasoningSource = removePendingAssistantMessages(currentList)
                val textReply = buildVideoSearchTextReply()
                copyAndFinishReasoning(reasoningSource, textReply)
                currentList.add(textReply)
                voiceKitManager.tts().startPlay(VIDEO_SEARCH_REPLY)
                currentList.add(
                    Message(
                        UUID.randomUUID().toString(),
                        sessionId.orEmpty(),
                        "assistant",
                        "video_search",
                        keyword,
                        null,
                        System.currentTimeMillis(),
                    ),
                )
                messages.value = currentList
                finishSending()
            }
        }

    private fun appendStreamContent(currentList: MutableList<Message>, delta: String) {
        val last = currentList.lastOrNull()
        if (last != null && last.role == "assistant" && last.isStreaming) {
            last.content += delta
            return
        }
        val placeholder = Message(
            UUID.randomUUID().toString(),
            sessionId.orEmpty(),
            "assistant",
            "text",
            delta,
            null,
            System.currentTimeMillis(),
        )
        placeholder.isStreaming = true
        if (ApiKeyManager.isReasoningDisplayEnabled(appContext)) {
            placeholder.startReasoning(System.currentTimeMillis())
        }
        currentList.add(placeholder)
    }

    private fun removePendingAssistantMessages(currentList: MutableList<Message>): Message? {
        var reasoningSource: Message? = null
        for (i in currentList.indices.reversed()) {
            val message = currentList[i]
            if (message.role == "assistant" && (message.contentType == "typing" || message.isStreaming)) {
                if (reasoningSource == null && message.isReasoningEnabled) {
                    reasoningSource = message
                }
                currentList.removeAt(i)
            }
        }
        return reasoningSource
    }

    private fun finishSending() {
        isLoading.value = false
        isSending.set(false)
        windowOverlayManager.endAutoShowVehicleChanges()
    }

    private fun injectNaviConfirmIfNeeded(afterCreatedAt: Long, beforeNavigationVersion: Int) {
        if (!shouldInjectNaviConfirm(beforeNavigationVersion)) return
        val destination = vehicleState.getDestination()
        if (destination.isNullOrEmpty()) return

        val currentList = currentMessagesCopy()
        currentList.removeAll { it.contentType == "navi_confirm" }
        val content = destination + "|" +
            (vehicleState.getDistance() ?: "") + "|" +
            (vehicleState.getEta() ?: "") + "|" +
            vehicleState.getLatitude() + "|" +
            vehicleState.getLongitude() + "|" +
            vehicleState.getBattery() + "|" +
            vehicleState.getRange()
        val card = Message(
            UUID.randomUUID().toString(),
            sessionId.orEmpty(),
            "assistant",
            "navi_confirm",
            content,
            null,
            maxOf(System.currentTimeMillis(), afterCreatedAt + 1),
        )
        currentList.add(card)
        messages.value = currentList
    }

    private fun currentMessagesCopy(): MutableList<Message> =
        messages.value?.let { ArrayList(it) } ?: ArrayList()

    private fun copyAndFinishReasoning(streamingMessage: Message?, fullMessage: Message?) {
        if (streamingMessage == null || fullMessage == null || !streamingMessage.isReasoningEnabled) return
        val now = System.currentTimeMillis()
        val start = if (streamingMessage.reasoningStartTime > 0) streamingMessage.reasoningStartTime else now
        fullMessage.startReasoning(start)
        fullMessage.appendReasoningContent(streamingMessage.reasoningContent)
        fullMessage.finishReasoning(now)
    }

    private fun buildVideoSearchTextReply(): Message =
        Message(
            UUID.randomUUID().toString(),
            sessionId.orEmpty(),
            "assistant",
            "text",
            VIDEO_SEARCH_REPLY,
            null,
            System.currentTimeMillis(),
        )

    companion object {
        private const val VIDEO_SEARCH_REPLY = "已为您找到以下视频结果"
    }
}
