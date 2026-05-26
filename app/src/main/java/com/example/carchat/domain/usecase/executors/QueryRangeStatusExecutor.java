package com.example.carchat.domain.usecase.executors;

import com.example.carchat.domain.model.ToolResult;
import com.example.carchat.domain.model.VehicleState;
import com.example.carchat.domain.usecase.ToolExecutor;

import javax.inject.Inject;

public class QueryRangeStatusExecutor implements ToolExecutor {
    private final VehicleState state;

    @Inject
    public QueryRangeStatusExecutor(VehicleState state) { this.state = state; }

    @Override
    public ToolResult execute(String argumentsJson) throws Exception {
        return new ToolResult(null, "query_range_status",
            ToolResult.Status.SUCCESS, "剩余续航" + state.getRange() + "km");
    }
}
