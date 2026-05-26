package com.example.carchat.domain.usecase.executors;

import com.example.carchat.domain.model.ToolResult;
import com.example.carchat.domain.model.VehicleState;
import com.example.carchat.domain.usecase.ToolExecutor;
import com.google.gson.Gson;
import com.google.gson.JsonObject;

import javax.inject.Inject;

public class MirrorControlExecutor implements ToolExecutor {
    private final VehicleState state;
    private final Gson gson = new Gson();

    @Inject
    public MirrorControlExecutor(VehicleState state) { this.state = state; }

    @Override
    public ToolResult execute(String argumentsJson) throws Exception {
        JsonObject args = gson.fromJson(argumentsJson, JsonObject.class);
        String side = args.get("side").getAsString();
        String action = args.get("action").getAsString();

        if ("fold".equals(action)) {
            state.setMirrorFold(side, true);
        } else if ("unfold".equals(action)) {
            state.setMirrorFold(side, false);
        } else if ("heat_on".equals(action)) {
            state.setMirrorHeating(side, true);
        } else if ("heat_off".equals(action)) {
            state.setMirrorHeating(side, false);
        }

        return new ToolResult(null, "mirror_control", ToolResult.Status.SUCCESS,
            "已" + action + " " + side + "后视镜");
    }
}
