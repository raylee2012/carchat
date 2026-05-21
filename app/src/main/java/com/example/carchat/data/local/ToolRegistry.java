package com.example.carchat.data.local;

import com.example.carchat.domain.model.Tool;
import com.example.carchat.domain.usecase.ToolDefinition;
import com.google.gson.Gson;
import com.google.gson.JsonArray;
import com.google.gson.JsonObject;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import javax.inject.Inject;
import javax.inject.Singleton;

@Singleton
public class ToolRegistry {
    private final Map<String, ToolDefinition> tools = new LinkedHashMap<>();
    private final Gson gson = new Gson();

    @Inject
    public ToolRegistry() {}

    public void register(ToolDefinition tool) {
        tools.put(tool.getName(), tool);
    }

    public List<ToolDefinition> getAllTools() {
        return new ArrayList<>(tools.values());
    }

    public ToolDefinition getTool(String name) {
        return tools.get(name);
    }

    public JsonArray toApiSchema() {
        JsonArray array = new JsonArray();
        for (ToolDefinition def : tools.values()) {
            JsonObject toolObj = new JsonObject();
            toolObj.addProperty("type", "function");
            toolObj.addProperty("name", def.getName());
            toolObj.addProperty("description", def.getDescription());
            JsonObject params = gson.fromJson(def.getParametersSchema(), JsonObject.class);
            toolObj.add("parameters", params);
            array.add(toolObj);
        }
        return array;
    }
}
