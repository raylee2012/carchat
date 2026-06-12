package com.example.carchat.ui.common;

import static org.junit.Assert.*;

import org.junit.Test;

public class VideoSearchHelperTest {

    @Test
    public void buildDouyinAppUri_usesDouyinSchemeAndEncodedKeyword() {
        String uri = VideoSearchHelper.buildDouyinAppUri("补胎 视频");

        assertTrue(uri.startsWith("snssdk2329://search?"));
        assertTrue(uri.contains("keyword=%E8%A1%A5%E8%83%8E%20%E8%A7%86%E9%A2%91"));
        assertTrue(uri.contains("type=1"));
    }

    @Test
    public void buildDouyinWebUri_usesEncodedKeywordAsFallback() {
        String uri = VideoSearchHelper.buildDouyinWebUri("补胎 视频");

        assertEquals(
            "https://www.douyin.com/search/%E8%A1%A5%E8%83%8E%20%E8%A7%86%E9%A2%91",
            uri);
    }

    @Test
    public void buildBilibiliAppUri_usesBilibiliSchemeAndEncodedKeyword() {
        String uri = VideoSearchHelper.buildBilibiliAppUri("补胎 视频");

        assertTrue(uri.startsWith("bilibili://search?"));
        assertTrue(uri.contains("keyword=%E8%A1%A5%E8%83%8E%20%E8%A7%86%E9%A2%91"));
    }

    @Test
    public void buildBilibiliWebUri_usesEncodedKeywordAsFallback() {
        String uri = VideoSearchHelper.buildBilibiliWebUri("补胎 视频");

        assertEquals(
            "https://search.bilibili.com/all?keyword=%E8%A1%A5%E8%83%8E%20%E8%A7%86%E9%A2%91",
            uri);
    }

    @Test
    public void buildIqiyiWebUri_usesEncodedKeywordAsFallback() {
        String uri = VideoSearchHelper.buildIqiyiWebUri("补胎 视频");

        assertEquals(
            "https://so.iqiyi.com/so/q_%E8%A1%A5%E8%83%8E%20%E8%A7%86%E9%A2%91",
            uri);
    }
}
