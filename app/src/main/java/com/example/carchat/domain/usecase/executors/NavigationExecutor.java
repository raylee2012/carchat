package com.example.carchat.domain.usecase.executors;

import com.example.carchat.domain.model.ToolResult;
import com.example.carchat.domain.model.VehicleState;
import com.example.carchat.domain.usecase.ToolExecutor;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import javax.inject.Inject;

public class NavigationExecutor implements ToolExecutor {

    private final VehicleState vehicleState;

    @Inject
    public NavigationExecutor(VehicleState vehicleState) {
        this.vehicleState = vehicleState;
    }

    @Override
    public ToolResult execute(String argumentsJson) {
        try {
            JsonObject args = JsonParser.parseString(argumentsJson).getAsJsonObject();

            String action = args.has("action") ? args.get("action").getAsString() : "start";

            if ("stop".equals(action)) {
                String wasGoing = vehicleState.getDestination();
                vehicleState.setDestination(null);
                vehicleState.setDistance(null);
                vehicleState.setEta(null);
                if (wasGoing != null && !wasGoing.isEmpty()) {
                    return new ToolResult(null, "navigation", ToolResult.Status.SUCCESS,
                        "已停止导航到" + wasGoing);
                }
                return new ToolResult(null, "navigation", ToolResult.Status.SUCCESS, "导航未开启");
            }

            String destination = args.has("destination") && !args.get("destination").isJsonNull()
                ? args.get("destination").getAsString() : null;
            String distance = args.has("distance") && !args.get("distance").isJsonNull()
                ? args.get("distance").getAsString() : null;
            String eta = args.has("eta") && !args.get("eta").isJsonNull()
                ? args.get("eta").getAsString() : null;

            if (destination != null) {
                vehicleState.setDestination(destination);
            }
            if (distance != null) {
                vehicleState.setDistance(distance);
            }
            if (eta != null) {
                vehicleState.setEta(eta);
            }

            String dest = vehicleState.getDestination();
            String dist = vehicleState.getDistance() != null ? vehicleState.getDistance() : "5.8km";
            String time = vehicleState.getEta() != null ? vehicleState.getEta() : "15min";
            return new ToolResult(null, "navigation", ToolResult.Status.SUCCESS,
                "已开始导航到" + dest + "，距离" + dist + "，预计" + time);
        } catch (Exception e) {
            return new ToolResult(null, "navigation", ToolResult.Status.ERROR,
                "导航失败: " + e.getMessage());
        }
    }
}
