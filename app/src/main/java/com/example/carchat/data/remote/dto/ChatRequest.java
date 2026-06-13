package com.example.carchat.data.remote.dto;

import com.google.gson.annotations.SerializedName;
import java.util.List;
import java.util.Map;

public class ChatRequest {
    private String model;
    private String instructions;
    private List<Map<String, Object>> input;
    @SerializedName("previous_response_id")
    private String previousResponseId;
    @SerializedName("tools")
    private com.google.gson.JsonArray toolsJson;
    private boolean stream;
    private com.google.gson.JsonObject thinking;

    public static class Tool {
        @SerializedName("type")
        private String type;

        public Tool(String type) { this.type = type; }
        public String getType() { return type; }
    }

    public ChatRequest(String model, String instructions,
                       List<Map<String, Object>> input,
                       com.google.gson.JsonArray toolsJson,
                       boolean webSearch, boolean stream,
                       boolean enableReasoning) {
        this(model, instructions, input, null, toolsJson, webSearch, stream, enableReasoning);
    }

    public ChatRequest(String model, String instructions,
                       List<Map<String, Object>> input,
                       String previousResponseId,
                       com.google.gson.JsonArray toolsJson,
                       boolean webSearch, boolean stream,
                       boolean enableReasoning) {
        this.model = model;
        this.instructions = instructions;
        this.input = input;
        this.previousResponseId = previousResponseId;
        this.toolsJson = toolsJson;
        this.stream = stream;
        if (webSearch) {
            if (this.toolsJson == null) {
                this.toolsJson = new com.google.gson.JsonArray();
            }
            com.google.gson.JsonObject webSearchTool = new com.google.gson.JsonObject();
            webSearchTool.addProperty("type", "web_search");
            this.toolsJson.add(webSearchTool);
        }
        this.thinking = new com.google.gson.JsonObject();
        if (enableReasoning) {
            this.thinking.addProperty("type", "enabled");
        } else {
            this.thinking.addProperty("type", "disabled");
        }
    }

    public String getModel() { return model; }
    public String getInstructions() { return instructions; }
    public List<Map<String, Object>> getInput() { return input; }
    public String getPreviousResponseId() { return previousResponseId; }
    public com.google.gson.JsonArray getToolsJson() { return toolsJson; }
    public boolean isStream() { return stream; }
}
