package com.example.carchat.domain.usecase.executors

import com.example.carchat.domain.model.ToolResult
import com.example.carchat.domain.model.VehicleState
import com.example.carchat.domain.usecase.ToolExecutor
import com.google.gson.Gson
import com.google.gson.JsonObject
import javax.inject.Inject

class CeilingScreenControlExecutor @Inject constructor(
    private val state: VehicleState,
) : ToolExecutor {
    private val gson = Gson()

    override fun execute(argumentsJson: String): ToolResult {
        val args = gson.fromJson(argumentsJson, JsonObject::class.java)
        val on = args.get("action").asString == "on"
        state.setCeilingScreenOn(on)
        return ToolResult(null, "ceiling_screen_control", ToolResult.Status.SUCCESS, "吸顶屏已" + if (on) "打开" else "关闭")
    }
}
