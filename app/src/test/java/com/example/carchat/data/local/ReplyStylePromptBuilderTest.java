package com.example.carchat.data.local;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class ReplyStylePromptBuilderTest {

    @Test
    public void normalStyle_hasNoExtraInstruction() {
        assertEquals("", ReplyStylePromptBuilder.buildInstruction(ReplyStylePromptBuilder.STYLE_NORMAL));
    }

    @Test
    public void humorStyle_buildsSafeHumorInstruction() {
        String instruction = ReplyStylePromptBuilder.buildInstruction(ReplyStylePromptBuilder.STYLE_HUMOR);

        assertTrue(instruction.contains("幽默"));
        assertTrue(instruction.contains("不要为了幽默编造事实"));
        assertTrue(instruction.contains("先说清楚"));
    }

    @Test
    public void unknownStyle_fallsBackToNormal() {
        assertEquals(
            ReplyStylePromptBuilder.STYLE_NORMAL,
            ReplyStylePromptBuilder.normalizeStyle("banana")
        );
    }

    @Test
    public void appendToInstructions_addsHumorInstructionAfterBaseText() {
        String instructions = ReplyStylePromptBuilder.appendToInstructions(
            "根据工具执行结果回复。",
            ReplyStylePromptBuilder.STYLE_HUMOR
        );

        assertTrue(instructions.startsWith("根据工具执行结果回复。"));
        assertTrue(instructions.contains("幽默"));
    }
}
