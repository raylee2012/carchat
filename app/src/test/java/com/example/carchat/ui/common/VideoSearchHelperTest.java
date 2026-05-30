package com.example.carchat.ui.common;

import static org.junit.Assert.*;

import org.junit.Test;

public class VideoSearchHelperTest {

    @Test
    public void buildDouyinAppUri_usesDouyinSchemeAndEncodedKeyword() {
        String uri = VideoSearchHelper.buildDouyinAppUri("\u8865\u80ce \u89c6\u9891");

        assertTrue(uri.startsWith("snssdk1128://search?"));
        assertTrue(uri.contains("keyword=%E8%A1%A5%E8%83%8E%20%E8%A7%86%E9%A2%91"));
    }

    @Test
    public void buildDouyinWebUri_usesEncodedKeywordAsFallback() {
        String uri = VideoSearchHelper.buildDouyinWebUri("\u8865\u80ce \u89c6\u9891");

        assertEquals(
            "https://www.douyin.com/search/%E8%A1%A5%E8%83%8E%20%E8%A7%86%E9%A2%91",
            uri);
    }
}
