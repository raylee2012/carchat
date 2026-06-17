package com.example.carchat.domain.model

data class ToolCallDecision(
    var toolCallId: String,
    var decision: Decision,
) {
    enum class Decision { APPROVED, REJECTED }
}
