package com.example.carchat.domain.usecase.executors

import com.example.carchat.domain.model.ToolResult
import com.example.carchat.domain.model.VehicleState
import com.example.carchat.domain.usecase.ToolExecutor
import com.google.gson.Gson
import com.google.gson.JsonObject
import javax.inject.Inject

class VehicleAcControlExecutor @Inject constructor(
    private val state: VehicleState,
) : ToolExecutor {
    private val gson = Gson()

    override fun execute(argumentsJson: String): ToolResult {
        val args = gson.fromJson(argumentsJson, JsonObject::class.java)
        val on = args.has("on") && args.get("on").asBoolean
        val temp = if (args.has("temperature")) args.get("temperature").asInt else 24
        val mode = if (args.has("mode")) args.get("mode").asString else "auto"
        val fan = if (args.has("fan_speed")) args.get("fan_speed").asInt else 3
        state.setAcOn(on)
        state.setAcTemperature(temp)
        state.setAcMode(mode)
        state.setAcFanSpeed(fan)
        if (args.has("airflow")) {
            state.setAcAirflow(args.get("airflow").asString)
        }
        return ToolResult(null, "vehicle_ac_control", ToolResult.Status.SUCCESS, state.getAcText())
    }
}
