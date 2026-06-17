package com.example.carchat.domain.model

data class ToolCall @JvmOverloads constructor(
    var id: String,
    var toolName: String,
    var argumentsJson: String,
    var status: Status = Status.PENDING,
) {
    enum class Status { PENDING, EXECUTING, SUCCESS, ERROR, USER_REJECTED }
}
