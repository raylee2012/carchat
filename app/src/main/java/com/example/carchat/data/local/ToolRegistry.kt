package com.example.carchat.data.local

import com.example.carchat.domain.usecase.ToolDefinition
import com.google.gson.Gson
import com.google.gson.JsonArray
import com.google.gson.JsonObject
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
open class ToolRegistry @Inject constructor() {
    private val tools = LinkedHashMap<String, ToolDefinition>()
    private val gson = Gson()

    open fun register(tool: ToolDefinition) {
        tools[tool.name] = tool
    }

    open fun getAllTools(): List<ToolDefinition> = ArrayList(tools.values)

    open fun getTool(name: String): ToolDefinition? = tools[name]

    open fun toApiSchema(): JsonArray {
        val array = JsonArray()
        for (def in tools.values) {
            val toolObj = JsonObject()
            toolObj.addProperty("type", "function")
            toolObj.addProperty("name", def.name)
            toolObj.addProperty("description", def.description)
            val params = gson.fromJson(def.parametersSchema, JsonObject::class.java)
            toolObj.add("parameters", params)
            array.add(toolObj)
        }
        return array
    }
}
