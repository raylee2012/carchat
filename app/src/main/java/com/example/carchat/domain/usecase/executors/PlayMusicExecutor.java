package com.example.carchat.domain.usecase.executors;

import com.example.carchat.domain.model.ToolResult;
import com.example.carchat.domain.model.VehicleState;
import com.example.carchat.domain.usecase.ToolExecutor;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;

import javax.inject.Inject;

public class PlayMusicExecutor implements ToolExecutor {

    private final VehicleState vehicleState;

    @Inject
    public PlayMusicExecutor(VehicleState vehicleState) {
        this.vehicleState = vehicleState;
    }

    @Override
    public ToolResult execute(String argumentsJson) {
        try {
            JsonObject args = JsonParser.parseString(argumentsJson).getAsJsonObject();

            String action = args.has("action") ? args.get("action").getAsString() : "play";
            String songName = args.has("song_name") && !args.get("song_name").isJsonNull()
                ? args.get("song_name").getAsString() : null;
            String artistName = args.has("artist") && !args.get("artist").isJsonNull()
                ? args.get("artist").getAsString() : null;

            if ("stop".equals(action)) {
                vehicleState.setPlaying(false);
                return new ToolResult(null, "play_music", ToolResult.Status.SUCCESS, "已停止播放");
            }

            if (songName != null) {
                vehicleState.setSongName(songName);
            }
            if (artistName != null) {
                vehicleState.setArtist(artistName);
            }
            vehicleState.setPlaying(true);

            String song = vehicleState.getSongName() != null ? vehicleState.getSongName() : "晴天";
            String artist = vehicleState.getArtist() != null ? vehicleState.getArtist() : "周杰伦";
            return new ToolResult(null, "play_music", ToolResult.Status.SUCCESS,
                "正在播放: " + song + " — " + artist);
        } catch (Exception e) {
            return new ToolResult(null, "play_music", ToolResult.Status.ERROR,
                "播放失败: " + e.getMessage());
        }
    }
}
