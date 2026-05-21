package com.example.carchat.domain.usecase;

import com.example.carchat.domain.model.Tool;
import com.google.gson.JsonObject;

public class ToolDefinition {
    private String name;
    private String description;
    private String parametersSchema;
    private Tool.Sensitivity sensitivity;
    private Tool.Mode defaultMode;
    private String parameterTemplate;
    private ParameterFormatter formatter;
    private ToolExecutor executor;

    public ToolDefinition(String name, String description, String parametersSchema,
                          Tool.Sensitivity sensitivity, Tool.Mode defaultMode,
                          String parameterTemplate, ParameterFormatter formatter,
                          ToolExecutor executor) {
        this.name = name;
        this.description = description;
        this.parametersSchema = parametersSchema;
        this.sensitivity = sensitivity;
        this.defaultMode = defaultMode;
        this.parameterTemplate = parameterTemplate;
        this.formatter = formatter;
        this.executor = executor;
    }

    public String getName() { return name; }
    public String getDescription() { return description; }
    public String getParametersSchema() { return parametersSchema; }
    public Tool.Sensitivity getSensitivity() { return sensitivity; }
    public Tool.Mode getDefaultMode() { return defaultMode; }
    public String getParameterTemplate() { return parameterTemplate; }
    public ParameterFormatter getFormatter() { return formatter; }
    public ToolExecutor getExecutor() { return executor; }
}
