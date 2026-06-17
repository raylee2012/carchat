package com.example.carchat.domain.usecase

import com.example.carchat.domain.model.ToolResult

fun interface ToolExecutor {
    @Throws(Exception::class)
    fun execute(argumentsJson: String): ToolResult
}
