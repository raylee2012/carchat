package com.example.carchat.domain.model

import java.util.function.Consumer
import kotlin.math.max
import kotlin.math.round

class Message(
    var id: String,
    var sessionId: String,
    var role: String,
    var contentType: String,
    var content: String,
    var fileUrl: String?,
    var createdAt: Long,
) {
    var isError: Boolean = false
    var isStreaming: Boolean = false
    var toolCallId: String? = null
    var toolCalls: List<ToolCall>? = null
    var mode: String? = null
    var originalUserText: String? = null

    @Transient
    var decisionConsumer: Consumer<List<ToolCallDecision>>? = null

    @Transient
    var reasoningContent: String? = null
        private set

    @Transient
    var isReasoningExpanded: Boolean = false

    @Transient
    var isReasoningFinished: Boolean = false
        private set

    @Transient
    var isReasoningEnabled: Boolean = false
        private set

    @Transient
    var reasoningStartTime: Long = 0
        private set

    @Transient
    var reasoningDurationMs: Long = 0
        private set

    fun hasReasoning(): Boolean = isReasoningEnabled

    fun startReasoning(nowMs: Long) {
        isReasoningEnabled = true
        isReasoningExpanded = true
        isReasoningFinished = false
        reasoningStartTime = nowMs
        reasoningDurationMs = 0
    }

    fun appendReasoningContent(delta: String?) {
        if (delta.isNullOrEmpty()) return
        isReasoningEnabled = true

        var combined = (reasoningContent ?: "") + delta
        if (combined.length > MAX_REASONING_CONTENT_LENGTH) {
            val suffixLength = MAX_REASONING_CONTENT_LENGTH - REASONING_OMITTED_PREFIX.length
            var startIndex = combined.length - suffixLength
            if (startIndex > 0 && Character.isLowSurrogate(combined[startIndex])) {
                startIndex++
            }
            combined = REASONING_OMITTED_PREFIX + combined.substring(startIndex)
        }
        reasoningContent = combined
    }

    fun finishReasoning(nowMs: Long) {
        isReasoningEnabled = true
        isReasoningExpanded = false
        isReasoningFinished = true
        reasoningDurationMs = max(0, nowMs - reasoningStartTime)
    }

    fun clearReasoning() {
        reasoningContent = null
        isReasoningExpanded = false
        isReasoningFinished = false
        isReasoningEnabled = false
        reasoningStartTime = 0
        reasoningDurationMs = 0
    }

    fun getReasoningDisplayText(): String {
        val content = reasoningContent
        if (!content.isNullOrEmpty()) return content
        return if (isReasoningFinished) NO_REASONING_SUMMARY_TEXT else THINKING_TEXT
    }

    fun getReasoningTitle(): String {
        if (!isReasoningFinished) return THINKING_TEXT
        val seconds = max(1, round(reasoningDurationMs / 1000.0).toLong())
        return "已思考 $seconds 秒"
    }

    companion object {
        private const val MAX_REASONING_CONTENT_LENGTH = 1000
        private const val REASONING_OMITTED_PREFIX = "...已省略较早的思考内容"
        private const val NO_REASONING_SUMMARY_TEXT = "本次没有返回详细思考摘要。"
        private const val THINKING_TEXT = "正在思考..."
    }
}
