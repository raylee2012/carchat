package com.example.carchat.domain.usecase.executors;

import com.example.carchat.domain.model.ToolResult;
import com.example.carchat.domain.model.VehicleState;
import com.example.carchat.domain.usecase.ToolExecutor;
import com.google.gson.Gson;
import com.google.gson.JsonObject;

import javax.inject.Inject;

public class WiperControlExecutor implements ToolExecutor {
    private final VehicleState state;
    private final Gson gson = new Gson();

    @Inject
    public WiperControlExecutor(VehicleState state) { this.state = state; }

    @Override
    public ToolResult execute(String argumentsJson) throws Exception {
        JsonObject args = gson.fromJson(argumentsJson, JsonObject.class);
        String position = args.get("position").getAsString();
        String action = args.get("action").getAsString();
        state.setWiper(position, action);
        return new ToolResult(null, "wiper_control", ToolResult.Status.SUCCESS,
            "已设置" + position + "雨刷为" + action);
    }
}
