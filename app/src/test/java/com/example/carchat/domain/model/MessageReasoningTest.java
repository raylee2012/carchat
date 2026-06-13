package com.example.carchat.domain.model;

import static org.junit.Assert.*;

import org.junit.Test;

public class MessageReasoningTest {

    @Test
    public void reasoningHiddenByDefault() {
        Message message = newMessage();

        assertFalse(message.isReasoningEnabled());
        assertFalse(message.isReasoningExpanded());
        assertFalse(message.isReasoningFinished());
        assertNull(message.getReasoningContent());
        assertEquals(0, message.getReasoningStartTime());
        assertEquals(0, message.getReasoningDurationMs());
    }

    @Test
    public void startReasoningShowsExpandedPlaceholder() {
        Message message = newMessage();

        message.startReasoning(1000);

        assertTrue(message.isReasoningEnabled());
        assertTrue(message.isReasoningExpanded());
        assertFalse(message.isReasoningFinished());
        assertEquals(1000, message.getReasoningStartTime());
        assertEquals("正在思考...", message.getReasoningDisplayText());
        assertEquals("正在思考...", message.getReasoningTitle());
    }

    @Test
    public void appendReasoningContentKeepsLatest1000CharsWithOmittedPrefix() {
        Message message = newMessage();
        message.startReasoning(1000);
        String first = repeat("a", 800);
        String second = repeat("b", 800);

        message.appendReasoningContent(first);
        message.appendReasoningContent(second);

        String content = message.getReasoningContent();
        assertTrue(content.startsWith("...已省略较早的思考内容"));
        assertTrue(content.length() <= 1000);
        assertFalse(content.contains(repeat("a", 600)));
        assertTrue(content.endsWith(repeat("b", 800)));
    }

    @Test
    public void appendReasoningContentDoesNotAddOmittedPrefixAtLimit() {
        Message message = newMessage();
        String contentAtLimit = repeat("a", 1000);

        message.appendReasoningContent(contentAtLimit);

        assertEquals(contentAtLimit, message.getReasoningContent());
        assertFalse(message.getReasoningContent().startsWith("...已省略较早的思考内容"));
    }

    @Test
    public void appendReasoningContentDoesNotLeaveIsolatedSurrogateWhenTruncated() {
        Message message = newMessage();

        message.appendReasoningContent("a" + repeat("😀", 500));

        String content = message.getReasoningContent();
        assertTrue(content.startsWith("...已省略较早的思考内容"));
        assertTrue(content.length() <= 1000);
        assertFalse(hasIsolatedSurrogate(content));
    }

    @Test
    public void finishReasoningCollapsesAndRecordsRoundedDuration() {
        Message message = newMessage();
        message.startReasoning(1000);

        message.finishReasoning(2400);

        assertTrue(message.isReasoningEnabled());
        assertFalse(message.isReasoningExpanded());
        assertTrue(message.isReasoningFinished());
        assertEquals(1400, message.getReasoningDurationMs());
        assertEquals("本次没有返回详细思考摘要。", message.getReasoningDisplayText());
        assertEquals("已思考 1 秒", message.getReasoningTitle());
    }

    @Test
    public void clearReasoningRemovesReasoningState() {
        Message message = newMessage();
        message.startReasoning(1000);
        message.appendReasoningContent("thinking");
        message.finishReasoning(2600);

        message.clearReasoning();

        assertFalse(message.isReasoningEnabled());
        assertFalse(message.isReasoningExpanded());
        assertFalse(message.isReasoningFinished());
        assertNull(message.getReasoningContent());
        assertEquals(0, message.getReasoningStartTime());
        assertEquals(0, message.getReasoningDurationMs());
    }

    private Message newMessage() {
        return new Message("id", "session", "assistant", "text", "", null, 0);
    }

    private String repeat(String value, int times) {
        StringBuilder builder = new StringBuilder(value.length() * times);
        for (int i = 0; i < times; i++) {
            builder.append(value);
        }
        return builder.toString();
    }

    private boolean hasIsolatedSurrogate(String value) {
        for (int i = 0; i < value.length(); i++) {
            char current = value.charAt(i);
            if (Character.isHighSurrogate(current)) {
                if (i + 1 >= value.length() || !Character.isLowSurrogate(value.charAt(i + 1))) {
                    return true;
                }
                i++;
            } else if (Character.isLowSurrogate(current)) {
                return true;
            }
        }
        return false;
    }
}
