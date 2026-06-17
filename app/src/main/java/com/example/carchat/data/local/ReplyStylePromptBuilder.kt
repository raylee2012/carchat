package com.example.carchat.data.local

object ReplyStylePromptBuilder {
    @JvmField
    val STYLE_NORMAL: String = "normal"

    @JvmField
    val STYLE_HUMOR: String = "humor"

    private const val HUMOR_INSTRUCTION =
        "回复风格：幽默。\n" +
            "请在保证事实准确、指令结果清楚的前提下，用轻松、有趣、适度幽默的语气回复。\n" +
            "不要为了幽默编造事实，不要影响车控、导航、设置等结果的准确性。\n" +
            "工具执行结果要先说清楚，再适当加一句轻松表达。"

    @JvmStatic
    fun normalizeStyle(style: String?): String = if (STYLE_HUMOR == style) STYLE_HUMOR else STYLE_NORMAL

    @JvmStatic
    fun buildInstruction(style: String?): String = if (STYLE_HUMOR == normalizeStyle(style)) HUMOR_INSTRUCTION else ""

    @JvmStatic
    fun appendToInstructions(baseInstructions: String?, style: String?): String {
        val styleInstruction = buildInstruction(style)
        if (styleInstruction.isEmpty()) {
            return baseInstructions ?: ""
        }
        if (baseInstructions.isNullOrBlank()) {
            return styleInstruction
        }
        return baseInstructions + "\n\n" + styleInstruction
    }
}
