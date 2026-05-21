package com.example.carchat.domain.usecase;

import com.example.carchat.domain.model.ToolResult;

public interface ToolExecutor {
    ToolResult execute(String argumentsJson) throws Exception;
}
