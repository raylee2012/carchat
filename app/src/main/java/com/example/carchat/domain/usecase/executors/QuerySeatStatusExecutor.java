package com.example.carchat.domain.usecase.executors;

import com.example.carchat.domain.model.ToolResult;
import com.example.carchat.domain.model.VehicleState;
import com.example.carchat.domain.usecase.ToolExecutor;

import javax.inject.Inject;

public class QuerySeatStatusExecutor implements ToolExecutor {
    private final VehicleState state;

    @Inject
    public QuerySeatStatusExecutor(VehicleState state) { this.state = state; }

    @Override
    public ToolResult execute(String argumentsJson) throws Exception {
        return new ToolResult(null, "query_seat_status",
            ToolResult.Status.SUCCESS, state.getSeatStatus());
    }
}
