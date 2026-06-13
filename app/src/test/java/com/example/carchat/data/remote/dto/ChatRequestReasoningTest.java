package com.example.carchat.data.remote.dto;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;

import com.google.gson.Gson;
import com.google.gson.JsonObject;

import org.junit.Test;

import java.util.ArrayList;

public class ChatRequestReasoningTest {

    private final Gson gson = new Gson();

    @Test
    public void enableReasoningTrue_serializesEnabledThinkingWithoutUnsupportedSummary() {
        ChatRequest request = new ChatRequest(
            "model",
            "instructions",
            new ArrayList<>(),
            null,
            false,
            true,
            true
        );

        JsonObject thinking = gson.toJsonTree(request)
            .getAsJsonObject()
            .getAsJsonObject("thinking");

        assertEquals("enabled", thinking.get("type").getAsString());
        assertFalse(thinking.has("summary"));
    }

    @Test
    public void enableReasoningFalse_serializesDisabledThinking() {
        ChatRequest request = new ChatRequest(
            "model",
            "instructions",
            new ArrayList<>(),
            null,
            false,
            true,
            false
        );

        JsonObject thinking = gson.toJsonTree(request)
            .getAsJsonObject()
            .getAsJsonObject("thinking");

        assertEquals("disabled", thinking.get("type").getAsString());
    }
}
