package com.example.carchat.domain.usecase.executors;

import com.example.carchat.domain.model.ToolResult;
import com.example.carchat.domain.model.VehicleState;
import com.example.carchat.domain.usecase.ToolExecutor;
import com.google.gson.Gson;
import com.google.gson.JsonObject;

import javax.inject.Inject;

public class DoorControlExecutor implements ToolExecutor {
    private final VehicleState state;
    private final Gson gson = new Gson();

    @Inject
    public DoorControlExecutor(VehicleState state) { this.state = state; }

    @Override
    public ToolResult execute(String argumentsJson) throws Exception {
        JsonObject args = gson.fromJson(argumentsJson, JsonObject.class);
        String position = args.get("position").getAsString();
        boolean lock = "lock".equals(args.get("action").getAsString());
        state.setDoorLocked(position, lock);
        String desc = lock ? "已上锁" : "已解锁";
        return new ToolResult(null, "door_control", ToolResult.Status.SUCCESS,
            desc + " " + position + "车门");
    }
}
