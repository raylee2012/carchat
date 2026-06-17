package com.example.carchat.data.remote;

import static org.junit.Assert.assertEquals;

import com.google.gson.Gson;
import com.google.gson.JsonObject;

import org.junit.Test;

public class ArkApiServiceReasoningTest {
    private final Gson gson = new Gson();

    @Test
    public void extractReasoningText_readsSummaryFromOutputItemDone() {
        JsonObject event = gson.fromJson(
            "{"
                + "\"type\":\"response.output_item.done\","
                + "\"item\":{"
                + "\"type\":\"reasoning\","
                + "\"summary\":[{\"type\":\"summary_text\",\"text\":\"先分析车控意图\"}]"
                + "}"
                + "}",
            JsonObject.class);

        assertEquals("先分析车控意图", ArkApiService.extractReasoningText(event));
    }

    @Test
    public void extractReasoningText_readsTopLevelReasoningSummaryTextDone() {
        JsonObject event = gson.fromJson(
            "{"
                + "\"type\":\"response.reasoning_summary_text.done\","
                + "\"text\":\"需要搜索视频\""
                + "}",
            JsonObject.class);

        assertEquals("需要搜索视频", ArkApiService.extractReasoningText(event));
    }

    @Test
    public void dedupeReasoningTextForAppend_ignoresDoneTextAlreadyBuiltFromDeltas() {
        assertEquals(
            "",
            ArkApiService.dedupeReasoningTextForAppend("先分析车控意图", "先分析车控意图"));
    }

    @Test
    public void dedupeReasoningTextForAppend_keepsOnlyMissingSuffixWhenDoneTextExtendsDeltas() {
        assertEquals(
            "，再搜索视频",
            ArkApiService.dedupeReasoningTextForAppend("先分析车控意图", "先分析车控意图，再搜索视频"));
    }
}
