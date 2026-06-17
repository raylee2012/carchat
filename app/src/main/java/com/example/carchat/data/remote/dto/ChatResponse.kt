package com.example.carchat.data.remote.dto

import com.google.gson.annotations.SerializedName

class ChatResponse {
    private var id: String? = null
    private var model: String? = null
    private var created: Long = 0
    private var objectType: String? = null
    private var choices: List<Choice>? = null

    @SerializedName("tool_calls")
    private var toolCalls: List<ToolCall>? = null

    class ToolCall {
        private var id: String? = null
        private var type: String? = null
        private var function: Function? = null

        class Function {
            private var name: String? = null
            private var arguments: String? = null

            fun getName(): String? = name
            fun getArguments(): String? = arguments
            fun setName(name: String?) { this.name = name }
            fun setArguments(arguments: String?) { this.arguments = arguments }
        }

        fun getId(): String? = id
        fun getType(): String? = type
        fun getFunction(): Function? = function
        fun setId(id: String?) { this.id = id }
        fun setType(type: String?) { this.type = type }
        fun setFunction(function: Function?) { this.function = function }
    }

    class Choice {
        private var index: Int = 0
        private var delta: Delta? = null

        @SerializedName("finish_reason")
        private var finishReason: String? = null

        fun getIndex(): Int = index
        fun getDelta(): Delta? = delta
        fun getFinishReason(): String? = finishReason
    }

    class Delta {
        private var content: String? = null
        private var role: String? = null

        @SerializedName("tool_calls")
        private var toolCalls: List<ToolCall>? = null

        fun getContent(): String? = content
        fun getRole(): String? = role
        fun getToolCalls(): List<ToolCall>? = toolCalls
    }

    fun getId(): String? = id
    fun getModel(): String? = model
    fun getCreated(): Long = created
    fun getObject(): String? = objectType
    fun getChoices(): List<Choice>? = choices
    fun getToolCalls(): List<ToolCall>? = toolCalls
}
