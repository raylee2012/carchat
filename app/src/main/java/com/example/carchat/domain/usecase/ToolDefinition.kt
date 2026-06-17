package com.example.carchat.domain.usecase

import com.example.carchat.domain.model.Tool

data class ToolDefinition(
    var name: String,
    var description: String,
    var parametersSchema: String,
    var sensitivity: Tool.Sensitivity,
    var defaultMode: Tool.Mode,
    var parameterTemplate: String?,
    var formatter: ParameterFormatter?,
    var executor: ToolExecutor,
)
