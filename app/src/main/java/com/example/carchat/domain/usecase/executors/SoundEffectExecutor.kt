package com.example.carchat.domain.usecase.executors

import com.example.carchat.domain.model.ToolResult
import com.example.carchat.domain.model.VehicleState
import com.example.carchat.domain.usecase.ToolExecutor
import com.google.gson.Gson
import com.google.gson.JsonObject
import javax.inject.Inject

class SoundEffectExecutor @Inject constructor(
    private val state: VehicleState,
) : ToolExecutor {
    private val gson = Gson()

    override fun execute(argumentsJson: String): ToolResult {
        val args = gson.fromJson(argumentsJson, JsonObject::class.java)
        val effect = args.get("effect").asString
        state.setSoundEffect(effect)
        val desc = when (effect) {
            "white_noise" -> "白噪音"
            "rain" -> "雨声"
            "ocean" -> "海浪"
            "stream" -> "溪流"
            "birdsong" -> "鸟鸣"
            else -> "已关闭"
        }
        return ToolResult(null, "sound_effect_control", ToolResult.Status.SUCCESS, "音效: " + desc)
    }
}
