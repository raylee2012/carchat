package com.example.carchat.domain.usecase.executors;

import com.example.carchat.domain.model.ToolResult;
import com.example.carchat.domain.model.VehicleState;
import com.example.carchat.domain.usecase.ToolExecutor;
import com.google.gson.Gson;
import com.google.gson.JsonObject;

import javax.inject.Inject;

public class SoundEffectExecutor implements ToolExecutor {
    private final VehicleState state;
    private final Gson gson = new Gson();

    @Inject
    public SoundEffectExecutor(VehicleState state) { this.state = state; }

    @Override
    public ToolResult execute(String argumentsJson) throws Exception {
        JsonObject args = gson.fromJson(argumentsJson, JsonObject.class);
        String effect = args.get("effect").getAsString();
        state.setSoundEffect(effect);

        String desc;
        switch (effect) {
            case "white_noise": desc = "白噪音"; break;
            case "rain": desc = "雨声"; break;
            case "ocean": desc = "海浪"; break;
            case "stream": desc = "溪流"; break;
            case "birdsong": desc = "鸟鸣"; break;
            default: desc = "已关闭";
        }
        return new ToolResult(null, "sound_effect_control", ToolResult.Status.SUCCESS,
            "音效: " + desc);
    }
}
