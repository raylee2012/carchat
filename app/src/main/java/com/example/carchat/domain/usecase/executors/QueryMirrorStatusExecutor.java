package com.example.carchat.domain.usecase.executors;

import com.example.carchat.domain.model.ToolResult;
import com.example.carchat.domain.model.VehicleState;
import com.example.carchat.domain.usecase.ToolExecutor;

import javax.inject.Inject;

public class QueryMirrorStatusExecutor implements ToolExecutor {
    private final VehicleState state;

    @Inject
    public QueryMirrorStatusExecutor(VehicleState state) { this.state = state; }

    @Override
    public ToolResult execute(String argumentsJson) throws Exception {
        return new ToolResult(null, "query_mirror_status",
            ToolResult.Status.SUCCESS, state.getMirrorStatus());
    }
}
