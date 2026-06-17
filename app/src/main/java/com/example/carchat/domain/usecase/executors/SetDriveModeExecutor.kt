package com.example.carchat.domain.usecase.executors

import com.example.carchat.domain.model.ToolResult
import com.example.carchat.domain.model.VehicleState
import com.example.carchat.domain.usecase.ToolExecutor
import com.google.gson.JsonParser
import javax.inject.Inject

class SetDriveModeExecutor @Inject constructor(
    private val vehicleState: VehicleState,
) : ToolExecutor {
    override fun execute(argumentsJson: String): ToolResult {
        val args = JsonParser.parseString(argumentsJson).asJsonObject
        val mode = if (args.has("mode")) args.get("mode").asString else ""
        val eco: Boolean
        val modeName: String
        when (mode) {
            "eco" -> {
                eco = true
                modeName = "ECO节能"
            }
            "normal" -> {
                eco = false
                modeName = "标准"
            }
            else -> return ToolResult(
                null,
                "set_drive_mode",
                ToolResult.Status.ERROR,
                "无效的驾驶模式: " + mode + "，可选: eco / normal",
            )
        }
        if (eco == vehicleState.isEcoMode()) {
            return ToolResult(null, "set_drive_mode", ToolResult.Status.SUCCESS, "已在" + modeName + "模式")
        }
        vehicleState.setEcoMode(eco)
        return ToolResult(null, "set_drive_mode", ToolResult.Status.SUCCESS, "已切换为" + modeName + "模式")
    }
}
