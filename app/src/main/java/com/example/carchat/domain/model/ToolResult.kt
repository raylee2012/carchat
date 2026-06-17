package com.example.carchat.domain.model

data class ToolResult(
    var toolCallId: String?,
    var toolName: String,
    var status: Status,
    var content: String,
) {
    enum class Status { SUCCESS, ERROR, USER_REJECTED }
}
