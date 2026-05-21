package com.example.carchat.domain.usecase.executors;

import com.example.carchat.domain.model.ToolResult;
import com.example.carchat.domain.usecase.ToolExecutor;

import javax.inject.Inject;

public class QueryAcStatusExecutor implements ToolExecutor {
    @Inject
    public QueryAcStatusExecutor() {}

    @Override
    public ToolResult execute(String argumentsJson) throws Exception {
        // TODO: 接入真实车控 SDK
        // 目前返回模拟数据
        return new ToolResult(
            null, "query_ac_status",
            ToolResult.Status.SUCCESS,
            "空调状态：开启，温度22°C，模式自动，风量3档"
        );
    }
}
