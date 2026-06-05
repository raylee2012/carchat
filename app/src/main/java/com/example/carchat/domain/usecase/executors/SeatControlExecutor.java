package com.example.carchat.domain.usecase.executors;

import com.example.carchat.domain.model.ToolResult;
import com.example.carchat.domain.model.VehicleState;
import com.example.carchat.domain.usecase.ToolExecutor;
import com.google.gson.Gson;
import com.google.gson.JsonObject;

import javax.inject.Inject;

public class SeatControlExecutor implements ToolExecutor {
    private final VehicleState state;
    private final Gson gson = new Gson();

    @Inject
    public SeatControlExecutor(VehicleState state) { this.state = state; }

    @Override
    public ToolResult execute(String argumentsJson) throws Exception {
        JsonObject args = gson.fromJson(argumentsJson, JsonObject.class);
        String position = args.get("position").getAsString();
        String action = args.get("action").getAsString();
        int value = args.has("value") ? args.get("value").getAsInt() : 1;

        if ("heating".equals(action)) {
            state.setSeatHeating(position, value);
        } else if ("cooling".equals(action)) {
            state.setSeatHeating(position, 0);
        } else if ("flatten".equals(action)) {
            state.setSeatPosition(position, "躺平");
        } else if ("restore".equals(action)) {
            state.setSeatPosition(position, "标准");
        } else if ("fold".equals(action)) {
            state.setSeatPosition(position, "收起");
        } else if ("unfold".equals(action)) {
            state.setSeatPosition(position, "标准");
        } else {
            state.setSeatPosition(position, action.equals("move_forward") ? "前移" + value : "后移" + value);
        }

        return new ToolResult(null, "seat_control", ToolResult.Status.SUCCESS,
            "已设置" + position + "座椅" + action + "为" + value);
    }
}
