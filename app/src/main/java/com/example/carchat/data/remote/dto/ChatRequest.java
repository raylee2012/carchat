package com.example.carchat.data.remote.dto;

import com.google.gson.annotations.SerializedName;
import java.util.List;
import java.util.Map;

public class ChatRequest {
    private String model;
    private String instructions;
    private List<Map<String, Object>> input;
    private List<Tool> tools;
    private com.google.gson.JsonArray toolsJson;
    private boolean stream;

    public static class Tool {
        @SerializedName("type")
        private String type;

        public Tool(String type) { this.type = type; }
        public String getType() { return type; }
    }

    public ChatRequest(String model, String instructions,
                       List<Map<String, Object>> input,
                       com.google.gson.JsonArray toolsJson,
                       boolean webSearch, boolean stream) {
        this.model = model;
        this.instructions = instructions;
        this.input = input;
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
    }

    public String getModel() { return model; }
    public String getInstructions() { return instructions; }
    public List<Map<String, Object>> getInput() { return input; }
    public List<Tool> getTools() { return tools; }
    public com.google.gson.JsonArray getToolsJson() { return toolsJson; }
    public boolean isStream() { return stream; }
}
