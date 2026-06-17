package com.example.carchat.domain.usecase.executors

import com.example.carchat.domain.model.ToolResult
import com.example.carchat.domain.model.VehicleState
import com.example.carchat.domain.usecase.ToolExecutor
import com.google.gson.Gson
import com.google.gson.JsonObject
import javax.inject.Inject

class SeatControlExecutor @Inject constructor(
    private val state: VehicleState,
) : ToolExecutor {
    private val gson = Gson()

    override fun execute(argumentsJson: String): ToolResult {
        val args = gson.fromJson(argumentsJson, JsonObject::class.java)
        val position = args.get("position").asString
        val action = args.get("action").asString
        val value = if (args.has("value")) args.get("value").asInt else 1

        when (action) {
            "heating" -> state.setSeatHeating(position, value)
            "cooling" -> state.setSeatHeating(position, 0)
            "fold" -> state.setSeatPosition(position, "收起")
            "unfold" -> state.setSeatPosition(position, "标准")
            "massage" -> state.setSeatPosition(position, "按摩中")
            else -> return ToolResult(null, "seat_control", ToolResult.Status.ERROR, "不支持的操作: " + action)
        }

        return ToolResult(null, "seat_control", ToolResult.Status.SUCCESS, "已设置" + position + "座椅" + action + "为" + value)
    }
}
