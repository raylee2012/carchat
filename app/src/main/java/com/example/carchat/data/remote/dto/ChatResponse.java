package com.example.carchat.data.remote.dto;

import com.google.gson.annotations.SerializedName;
import java.util.List;

public class ChatResponse {
    private String id;
    private String model;
    private long created;
    private String object;
    private List<Choice> choices;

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

        public String getContent() { return content; }
        public String getRole() { return role; }
    }

    public String getId() { return id; }
    public String getModel() { return model; }
    public long getCreated() { return created; }
    public String getObject() { return object; }
    public List<Choice> getChoices() { return choices; }
}
