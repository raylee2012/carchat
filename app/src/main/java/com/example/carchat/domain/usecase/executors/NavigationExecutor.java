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
                        "\u5df2\u505c\u6b62\u5bfc\u822a\u5230" + wasGoing);
                }
                return new ToolResult(null, "navigation", ToolResult.Status.SUCCESS, "\u5bfc\u822a\u672a\u5f00\u542f");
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
            if (args.has("lat") && !args.get("lat").isJsonNull()
                && args.has("lon") && !args.get("lon").isJsonNull()) {
                double lat = args.get("lat").getAsDouble();
                double lon = args.get("lon").getAsDouble();
                if (lat >= -90 && lat <= 90 && lon >= -180 && lon <= 180) {
                    vehicleState.setLatitude(lat);
                    vehicleState.setLongitude(lon);
                }
            }

            String dest = vehicleState.getDestination();
            StringBuilder result = new StringBuilder();
            result.append("\u5df2\u8bbe\u7f6e\u5bfc\u822a\u5230").append(dest);
            if (vehicleState.hasCoordinates()) {
                result.append("\uff0c\u5750\u6807\u5df2\u8bb0\u5f55");
            } else {
                String dist = vehicleState.getDistance() != null ? vehicleState.getDistance() : "5.8km";
                String time = vehicleState.getEta() != null ? vehicleState.getEta() : "15min";
                result.append("\uff0c\u8ddd\u79bb").append(dist)
                    .append("\uff0c\u9884\u8ba1").append(time);
            }

            int battery = vehicleState.getBattery();
            int range = vehicleState.getRange();
            if (battery < 10) {
                result.append("\n\n\u8b66\u544a\uff1a\u5f53\u524d\u7535\u91cf\u4ec5").append(battery)
                    .append("%\uff0c\u7eed\u822a").append(range)
                    .append("km\uff0c\u7535\u91cf\u8fc7\u4f4e\u53ef\u80fd\u65e0\u6cd5\u5230\u8fbe\u76ee\u7684\u5730\uff0c\u5efa\u8bae\u5148\u53bb\u6700\u8fd1\u7684\u5145\u7535\u7ad9\u5145\u7535\u3002");
            }

            return new ToolResult(null, "navigation", ToolResult.Status.SUCCESS, result.toString());
        } catch (Exception e) {
            return new ToolResult(null, "navigation", ToolResult.Status.ERROR,
                "\u5bfc\u822a\u5931\u8d25: " + e.getMessage());
        }
    }
}
