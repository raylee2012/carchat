package com.example.carchat.domain.usecase.executors;

import com.example.carchat.domain.model.ToolResult;
import com.example.carchat.domain.model.VehicleState;
import com.example.carchat.domain.usecase.ToolExecutor;
import com.google.gson.Gson;
import com.google.gson.JsonObject;

import javax.inject.Inject;

public class LightControlExecutor implements ToolExecutor {
    private final VehicleState state;
    private final Gson gson = new Gson();

    @Inject
    public LightControlExecutor(VehicleState state) { this.state = state; }

    @Override
    public ToolResult execute(String argumentsJson) throws Exception {
        JsonObject args = gson.fromJson(argumentsJson, JsonObject.class);
        String light = args.get("light").getAsString();
        boolean on = "on".equals(args.get("action").getAsString());
        state.setLight(light, on);
        return new ToolResult(null, "light_control", ToolResult.Status.SUCCESS,
            "已" + (on ? "开启" : "关闭") + " " + light);
    }
}
