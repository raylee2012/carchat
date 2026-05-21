package com.example.carchat.domain.usecase.executors;

import com.example.carchat.domain.model.ToolResult;
import com.example.carchat.domain.usecase.ToolExecutor;
import com.google.gson.Gson;
import com.google.gson.JsonObject;

import javax.inject.Inject;

public class VehicleAcControlExecutor implements ToolExecutor {
    private final Gson gson = new Gson();

    @Inject
    public VehicleAcControlExecutor() {}

    @Override
    public ToolResult execute(String argumentsJson) throws Exception {
        JsonObject args = gson.fromJson(argumentsJson, JsonObject.class);
        boolean on = args.has("on") && args.get("on").getAsBoolean();
        int temp = args.has("temperature") ? args.get("temperature").getAsInt() : 24;
        String mode = args.has("mode") ? args.get("mode").getAsString() : "auto";

        // TODO: 接入真实车控 SDK
        return new ToolResult(
            null, "vehicle_ac_control",
            ToolResult.Status.SUCCESS,
            String.format("已%s空调，温度%d°C，模式%s",
                on ? "开启" : "关闭", temp, mode)
        );
    }
}
