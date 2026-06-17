package com.example.carchat.domain.usecase.executors

import com.example.carchat.domain.model.ToolResult
import com.example.carchat.domain.model.VehicleState
import com.example.carchat.domain.usecase.ToolExecutor
import com.google.gson.Gson
import com.google.gson.JsonObject
import javax.inject.Inject

class AmbientLightControlExecutor @Inject constructor(
    private val state: VehicleState,
) : ToolExecutor {
    private val gson = Gson()

    override fun execute(argumentsJson: String): ToolResult {
        val args = gson.fromJson(argumentsJson, JsonObject::class.java)
        if (args.has("color")) {
            state.setAmbientColor(args.get("color").asString)
        }
        if (args.has("mode")) {
            state.setAmbientMode(args.get("mode").asString)
        }
        val curColor = state.getAmbientColor()
        val curMode = state.getAmbientMode()
        val desc = if (curColor == "off") "氛围灯已关闭" else "氛围灯: " + curColor + " " + curMode
        return ToolResult(null, "ambient_light_control", ToolResult.Status.SUCCESS, desc)
    }
}
