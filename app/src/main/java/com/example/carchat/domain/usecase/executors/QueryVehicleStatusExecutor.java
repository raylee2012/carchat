package com.example.carchat.domain.usecase.executors;

import com.example.carchat.domain.model.ToolResult;
import com.example.carchat.domain.usecase.ToolExecutor;

import javax.inject.Inject;

public class QueryVehicleStatusExecutor implements ToolExecutor {
    @Inject
    public QueryVehicleStatusExecutor() {}

    @Override
    public ToolResult execute(String argumentsJson) throws Exception {
        // TODO: 接入真实车控 SDK
        return new ToolResult(
            null, "query_vehicle_status",
            ToolResult.Status.SUCCESS,
            "电量78%，剩余续航320km，胎压正常，车门已锁"
        );
    }
}
