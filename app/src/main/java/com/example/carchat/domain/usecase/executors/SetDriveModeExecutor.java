package com.example.carchat.domain.usecase.executors;

import com.example.carchat.domain.model.ToolResult;
import com.example.carchat.domain.model.VehicleState;
import com.example.carchat.domain.usecase.ToolExecutor;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import javax.inject.Inject;

public class SetDriveModeExecutor implements ToolExecutor {

    private final VehicleState vehicleState;

    @Inject
    public SetDriveModeExecutor(VehicleState vehicleState) {
        this.vehicleState = vehicleState;
    }

    @Override
    public ToolResult execute(String argumentsJson) throws Exception {
        JsonObject args = JsonParser.parseString(argumentsJson).getAsJsonObject();
        String mode = args.has("mode") ? args.get("mode").getAsString() : "";
        boolean eco;
        String modeName;
        switch (mode) {
            case "eco":
                eco = true;
                modeName = "ECO节能";
                break;
            case "normal":
                eco = false;
                modeName = "标准";
                break;
            default:
                return new ToolResult(null, "set_drive_mode",
                        ToolResult.Status.ERROR,
                        "无效的驾驶模式: " + mode + "，可选: eco / normal");
        }
        if (eco == vehicleState.isEcoMode()) {
            return new ToolResult(null, "set_drive_mode",
                    ToolResult.Status.SUCCESS, "已在" + modeName + "模式");
        }
        vehicleState.setEcoMode(eco);
        return new ToolResult(null, "set_drive_mode",
                ToolResult.Status.SUCCESS, "已切换为" + modeName + "模式");
    }
}
