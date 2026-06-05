package com.example.carchat.domain.usecase.executors;

import com.example.carchat.domain.model.ToolResult;
import com.example.carchat.domain.model.VehicleState;
import com.example.carchat.domain.usecase.ToolExecutor;
import com.google.gson.Gson;
import com.google.gson.JsonObject;

import javax.inject.Inject;

public class CeilingScreenControlExecutor implements ToolExecutor {
    private final VehicleState state;
    private final Gson gson = new Gson();

    @Inject
    public CeilingScreenControlExecutor(VehicleState state) { this.state = state; }

    @Override
    public ToolResult execute(String argumentsJson) throws Exception {
        JsonObject args = gson.fromJson(argumentsJson, JsonObject.class);
        boolean on = "on".equals(args.get("action").getAsString());
        state.setCeilingScreenOn(on);
        return new ToolResult(null, "ceiling_screen_control", ToolResult.Status.SUCCESS,
            "吸顶屏已" + (on ? "打开" : "关闭"));
    }
}
