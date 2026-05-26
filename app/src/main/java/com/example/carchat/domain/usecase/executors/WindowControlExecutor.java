package com.example.carchat.domain.usecase.executors;

import com.example.carchat.domain.model.ToolResult;
import com.example.carchat.domain.model.VehicleState;
import com.example.carchat.domain.usecase.ToolExecutor;
import com.google.gson.Gson;
import com.google.gson.JsonObject;

import javax.inject.Inject;

public class WindowControlExecutor implements ToolExecutor {
    private final VehicleState state;
    private final Gson gson = new Gson();

    @Inject
    public WindowControlExecutor(VehicleState state) { this.state = state; }

    @Override
    public ToolResult execute(String argumentsJson) throws Exception {
        JsonObject args = gson.fromJson(argumentsJson, JsonObject.class);
        String position = args.get("position").getAsString();
        boolean open = "open".equals(args.get("action").getAsString());
        int percentage = args.has("percentage") ? args.get("percentage").getAsInt() : 100;
        state.setWindow(position, open, percentage);
        String desc = open ? "已开启" + percentage + "%" : "已关闭";
        return new ToolResult(null, "window_control", ToolResult.Status.SUCCESS,
            desc + " " + position + "车窗");
    }
}
