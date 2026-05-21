package com.example.carchat.domain.model;

public class Tool {
    private String name;
    private String description;
    private String parametersSchema;
    private Sensitivity sensitivity;
    private Mode defaultMode;

    public enum Sensitivity { LOW, HIGH }
    public enum Mode { SILENT, VISIBLE }

    public Tool(String name, String description, String parametersSchema,
                Sensitivity sensitivity, Mode defaultMode) {
        this.name = name;
        this.description = description;
        this.parametersSchema = parametersSchema;
        this.sensitivity = sensitivity;
        this.defaultMode = defaultMode;
    }

    public String getName() { return name; }
    public String getDescription() { return description; }
    public String getParametersSchema() { return parametersSchema; }
    public Sensitivity getSensitivity() { return sensitivity; }
    public Mode getDefaultMode() { return defaultMode; }
}
