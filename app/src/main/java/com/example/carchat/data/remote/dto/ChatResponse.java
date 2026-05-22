package com.example.carchat.data.remote.dto;

import com.google.gson.annotations.SerializedName;
import java.util.List;

public class ChatResponse {
    private String id;
    private String model;
    private long created;
    private String object;
    private List<Choice> choices;
    private List<ToolCall> tool_calls;

    public static class ToolCall {
        private String id;
        private String type;
        private Function function;

        public static class Function {
            private String name;
            private String arguments;
            public String getName() { return name; }
            public String getArguments() { return arguments; }
            public void setName(String name) { this.name = name; }
            public void setArguments(String arguments) { this.arguments = arguments; }
        }

        public String getId() { return id; }
        public String getType() { return type; }
        public Function getFunction() { return function; }
        public void setId(String id) { this.id = id; }
        public void setType(String type) { this.type = type; }
        public void setFunction(Function function) { this.function = function; }
    }

    public static class Choice {
        private int index;
        private Delta delta;
        @SerializedName("finish_reason")
        private String finishReason;

        public int getIndex() { return index; }
        public Delta getDelta() { return delta; }
        public String getFinishReason() { return finishReason; }
    }

    public static class Delta {
        private String content;
        private String role;
        private List<ToolCall> tool_calls;

        public String getContent() { return content; }
        public String getRole() { return role; }
        public List<ToolCall> getToolCalls() { return tool_calls; }
    }

    public String getId() { return id; }
    public String getModel() { return model; }
    public long getCreated() { return created; }
    public String getObject() { return object; }
    public List<Choice> getChoices() { return choices; }
    public List<ToolCall> getToolCalls() { return tool_calls; }
}
