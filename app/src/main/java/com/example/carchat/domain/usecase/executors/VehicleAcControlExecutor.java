package com.example.carchat.domain.usecase.executors;

import com.example.carchat.domain.model.ToolResult;
import com.example.carchat.domain.model.VehicleState;
import com.example.carchat.domain.usecase.ToolExecutor;
import com.google.gson.Gson;
import com.google.gson.JsonObject;

import javax.inject.Inject;

public class VehicleAcControlExecutor implements ToolExecutor {
    private final VehicleState state;
    private final Gson gson = new Gson();

    @Inject
    public VehicleAcControlExecutor(VehicleState state) {
        this.state = state;
    }

    @Override
    public ToolResult execute(String argumentsJson) throws Exception {
        JsonObject args = gson.fromJson(argumentsJson, JsonObject.class);
        boolean on = args.has("on") && args.get("on").getAsBoolean();
        int temp = args.has("temperature") ? args.get("temperature").getAsInt() : 24;
        String mode = args.has("mode") ? args.get("mode").getAsString() : "auto";
        int fan = args.has("fan_speed") ? args.get("fan_speed").getAsInt() : 3;
        state.setAcOn(on);
        state.setAcTemperature(temp);
        state.setAcMode(mode);
        state.setAcFanSpeed(fan);
        if (args.has("airflow")) {
            state.setAcAirflow(args.get("airflow").getAsString());
        }
        return new ToolResult(
            null, "vehicle_ac_control",
            ToolResult.Status.SUCCESS, state.getAcText()
        );
    }
}
