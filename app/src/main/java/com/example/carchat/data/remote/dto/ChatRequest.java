package com.example.carchat.data.remote.dto;

import com.google.gson.annotations.SerializedName;
import java.util.List;
import java.util.Map;

public class ChatRequest {
    private String model;
    private List<Map<String, Object>> input;
    private List<Tool> tools;
    private boolean stream;

    public static class Tool {
        @SerializedName("type")
        private String type;

        public Tool(String type) { this.type = type; }
        public String getType() { return type; }
    }

    public ChatRequest(String model, List<Map<String, Object>> input,
                       boolean webSearch, boolean stream) {
        this.model = model;
        this.input = input;
        this.stream = stream;
        if (webSearch) {
            this.tools = List.of(new Tool("web_search"));
        }
    }

    public String getModel() { return model; }
    public List<Map<String, Object>> getInput() { return input; }
    public List<Tool> getTools() { return tools; }
    public boolean isStream() { return stream; }
}
