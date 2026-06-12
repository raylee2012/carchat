package com.example.carchat.data.local;

public final class ReplyStylePromptBuilder {
    public static final String STYLE_NORMAL = "normal";
    public static final String STYLE_HUMOR = "humor";

    private static final String HUMOR_INSTRUCTION =
        "回复风格：幽默。\n"
            + "请在保证事实准确、指令结果清楚的前提下，用轻松、有趣、适度幽默的语气回复。\n"
            + "不要为了幽默编造事实，不要影响车控、导航、设置等结果的准确性。\n"
            + "工具执行结果要先说清楚，再适当加一句轻松表达。";

    private ReplyStylePromptBuilder() {
    }

    public static String normalizeStyle(String style) {
        return STYLE_HUMOR.equals(style) ? STYLE_HUMOR : STYLE_NORMAL;
    }

    public static String buildInstruction(String style) {
        return STYLE_HUMOR.equals(normalizeStyle(style)) ? HUMOR_INSTRUCTION : "";
    }

    public static String appendToInstructions(String baseInstructions, String style) {
        String styleInstruction = buildInstruction(style);
        if (styleInstruction.isEmpty()) {
            return baseInstructions;
        }
        if (baseInstructions == null || baseInstructions.trim().isEmpty()) {
            return styleInstruction;
        }
        return baseInstructions + "\n\n" + styleInstruction;
    }
}
