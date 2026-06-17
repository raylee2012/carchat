package com.example.carchat.domain.usecase.executors

import com.example.carchat.domain.model.ToolResult
import com.example.carchat.domain.usecase.ToolExecutor
import com.google.gson.Gson
import com.google.gson.JsonObject
import javax.inject.Inject

class VideoSearchExecutor @Inject constructor() : ToolExecutor {
    private val gson = Gson()

    override fun execute(argumentsJson: String): ToolResult {
        val keyword = parseKeyword(argumentsJson)
        return if (keyword.isNullOrEmpty()) {
            ToolResult("", "video_search", ToolResult.Status.ERROR, "缺少视频搜索关键词")
        } else {
            ToolResult("", "video_search", ToolResult.Status.SUCCESS, "已准备视频搜索：$keyword")
        }
    }

    fun parseKeyword(argumentsJson: String?): String? {
        if (argumentsJson.isNullOrBlank()) return null
        return try {
            val obj = gson.fromJson(argumentsJson, JsonObject::class.java)
            if (obj != null && obj.has("keyword") && obj.get("keyword").isJsonPrimitive) {
                obj.get("keyword").asString.trim().ifEmpty { null }
            } else {
                null
            }
        } catch (e: Exception) {
            null
        }
    }
}
