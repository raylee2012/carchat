package com.example.carchat.data.remote.dto

import com.google.gson.JsonArray
import com.google.gson.JsonObject
import com.google.gson.annotations.SerializedName

class ChatRequest constructor(
    private var model: String,
    private var instructions: String?,
    private var input: List<Map<String, Any>>,
    @SerializedName("previous_response_id")
    private var previousResponseId: String? = null,
    @SerializedName("tools")
    private var toolsJson: JsonArray?,
    webSearch: Boolean,
    private var stream: Boolean,
    enableReasoning: Boolean,
) {
    constructor(
        model: String,
        instructions: String?,
        input: List<Map<String, Any>>,
        toolsJson: JsonArray?,
        webSearch: Boolean,
        stream: Boolean,
        enableReasoning: Boolean,
    ) : this(model, instructions, input, null, toolsJson, webSearch, stream, enableReasoning)

    private var thinking: JsonObject = JsonObject()

    init {
        if (webSearch) {
            if (toolsJson == null) {
                toolsJson = JsonArray()
            }
            val webSearchTool = JsonObject()
            webSearchTool.addProperty("type", "web_search")
            toolsJson?.add(webSearchTool)
        }
        thinking.addProperty("type", if (enableReasoning) "enabled" else "disabled")
    }

    class Tool(
        @SerializedName("type")
        private var type: String,
    ) {
        fun getType(): String = type
    }

    fun getModel(): String = model
    fun getInstructions(): String? = instructions
    fun getInput(): List<Map<String, Any>> = input
    fun getPreviousResponseId(): String? = previousResponseId
    fun getToolsJson(): JsonArray? = toolsJson
    fun isStream(): Boolean = stream
}
