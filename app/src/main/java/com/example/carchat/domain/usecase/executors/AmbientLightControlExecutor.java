package com.example.carchat.domain.usecase.executors;

import com.example.carchat.domain.model.ToolResult;
import com.example.carchat.domain.model.VehicleState;
import com.example.carchat.domain.usecase.ToolExecutor;
import com.google.gson.Gson;
import com.google.gson.JsonObject;

import javax.inject.Inject;

public class AmbientLightControlExecutor implements ToolExecutor {
    private final VehicleState state;
    private final Gson gson = new Gson();

    @Inject
    public AmbientLightControlExecutor(VehicleState state) { this.state = state; }

    @Override
    public ToolResult execute(String argumentsJson) throws Exception {
        JsonObject args = gson.fromJson(argumentsJson, JsonObject.class);

        if (args.has("color")) {
            state.setAmbientColor(args.get("color").getAsString());
        }
        if (args.has("mode")) {
            state.setAmbientMode(args.get("mode").getAsString());
        }

        String curColor = state.getAmbientColor();
        String curMode = state.getAmbientMode();
        String desc = "off".equals(curColor)
            ? "氛围灯已关闭"
            : "氛围灯: " + curColor + " " + curMode;

        return new ToolResult(null, "ambient_light_control", ToolResult.Status.SUCCESS, desc);
    }
}
