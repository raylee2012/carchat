package com.example.carchat.domain.usecase.executors

import com.example.carchat.domain.model.ToolResult
import com.example.carchat.domain.model.VehicleState
import com.example.carchat.domain.usecase.ToolExecutor
import com.google.gson.JsonParser
import javax.inject.Inject

class PlayMusicExecutor @Inject constructor(
    private val vehicleState: VehicleState,
) : ToolExecutor {
    override fun execute(argumentsJson: String): ToolResult {
        return try {
            val args = JsonParser.parseString(argumentsJson).asJsonObject
            val action = if (args.has("action")) args.get("action").asString else "play"
            val songName = if (args.has("song_name") && !args.get("song_name").isJsonNull) {
                args.get("song_name").asString
            } else {
                null
            }
            val artistName = if (args.has("artist") && !args.get("artist").isJsonNull) {
                args.get("artist").asString
            } else {
                null
            }

            if (action == "stop") {
                vehicleState.setPlaying(false)
                return ToolResult(null, "play_music", ToolResult.Status.SUCCESS, "已停止播放")
            }

            songName?.let { vehicleState.setSongName(it) }
            artistName?.let { vehicleState.setArtist(it) }
            vehicleState.setPlaying(true)

            val song = vehicleState.getSongName() ?: "晴天"
            val artist = vehicleState.getArtist() ?: "周杰伦"
            ToolResult(null, "play_music", ToolResult.Status.SUCCESS, "正在播放: $song — $artist")
        } catch (e: Exception) {
            ToolResult(null, "play_music", ToolResult.Status.ERROR, "播放失败: ${e.message}")
        }
    }
}
