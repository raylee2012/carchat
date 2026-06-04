package com.example.carchat.ui.common;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.widget.Toast;

import com.example.carchat.data.local.ApiKeyManager;

import java.io.UnsupportedEncodingException;
import java.net.URLEncoder;

public class VideoSearchHelper {

    private static final String DOUYIN_PACKAGE = "com.ss.android.ugc.aweme.lite";
    private static final String DOUYIN_APP_SEARCH = "snssdk2329://search?keyword=%s&type=1";
    private static final String DOUYIN_WEB_SEARCH = "https://www.douyin.com/search/%s";
    private static final String BILIBILI_PACKAGE = "tv.danmaku.bili";
    private static final String BILIBILI_APP_SEARCH = "bilibili://search?keyword=%s";
    private static final String BILIBILI_WEB_SEARCH = "https://search.bilibili.com/all?keyword=%s";
    private static final String IQIYI_PACKAGE = "com.qiyi.video";
    private static final String IQIYI_WEB_SEARCH = "https://so.iqiyi.com/so/q_%s";
    private static final String[] SEARCH_VERBS = {"\u641c\u7d22", "\u627e\u4e2a", "\u641c", "\u627e", "\u67e5"};

    public static String extractVideoSearchKeyword(String text) {
        if (text == null) return null;
        String trimmed = text.trim();
        if (trimmed.isEmpty() || !trimmed.contains("\u89c6\u9891")) return null;

        boolean hasSearchVerb = false;
        for (String verb : SEARCH_VERBS) {
            if (trimmed.contains(verb)) {
                hasSearchVerb = true;
                break;
            }
        }
        if (!hasSearchVerb) return null;

        String keyword = trimmed;
        for (String verb : SEARCH_VERBS) {
            keyword = keyword.replace(verb, " ");
        }
        keyword = keyword.replace("\u89c6\u9891", " ");
        keyword = keyword
            .replace("\u5e2e\u6211", " ")
            .replace("\u7ed9\u6211", " ")
            .replace("\u4e00\u4e2a", " ")
            .replace("\u4e00\u4e0b", " ")
            .replace("\u4e00\u6bb5", " ")
            .replace("\u7684", " ")
            .replace("\u4e2a", " ")
            .trim()
            .replaceAll("\\s+", " ");

        return keyword.isEmpty() ? trimmed : keyword;
    }

    /* 根据用户设置，跳转到对应平台搜索 */
    public static void openVideoSearch(Context context, String keyword) {
        String platform = ApiKeyManager.getVideoSearchPlatform(context);
        switch (platform) {
            case ApiKeyManager.PLATFORM_BILIBILI:
                openBilibiliSearch(context, keyword);
                break;
            case ApiKeyManager.PLATFORM_IQIYI:
                openIqiyiSearch(context, keyword);
                break;
            default:
                openDouyinSearch(context, keyword);
                break;
        }
    }

    private static void openDouyinSearch(Context context, String keyword) {
        if (keyword == null || keyword.trim().isEmpty()) return;

        Intent appIntent = new Intent(Intent.ACTION_VIEW, Uri.parse(buildDouyinAppUri(keyword)));
        appIntent.setPackage(DOUYIN_PACKAGE);
        appIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);

        try {
            context.startActivity(appIntent);
            Toast.makeText(context, "\u6b63\u5728\u8df3\u8f6c\u6296\u97f3", Toast.LENGTH_SHORT).show();
            return;
        } catch (Exception ignored) {}

        Intent webIntent = new Intent(Intent.ACTION_VIEW, Uri.parse(buildDouyinWebUri(keyword)));
        webIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        try {
            context.startActivity(webIntent);
            Toast.makeText(context, "\u672a\u5b89\u88c5\u6296\u97f3\uff0c\u5df2\u6253\u5f00\u7f51\u9875\u7248", Toast.LENGTH_SHORT).show();
        } catch (Exception e) {
            Toast.makeText(context, "\u8df3\u8f6c\u5931\u8d25", Toast.LENGTH_SHORT).show();
        }
    }

    private static void openBilibiliSearch(Context context, String keyword) {
        if (keyword == null || keyword.trim().isEmpty()) return;

        Intent appIntent = new Intent(Intent.ACTION_VIEW, Uri.parse(buildBilibiliAppUri(keyword)));
        appIntent.setPackage(BILIBILI_PACKAGE);
        appIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);

        try {
            context.startActivity(appIntent);
            Toast.makeText(context, "\u6b63\u5728\u8df3\u8f6cB\u7ad9", Toast.LENGTH_SHORT).show();
            return;
        } catch (Exception ignored) {}

        Intent webIntent = new Intent(Intent.ACTION_VIEW, Uri.parse(buildBilibiliWebUri(keyword)));
        webIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        try {
            context.startActivity(webIntent);
            Toast.makeText(context, "\u672a\u5b89\u88c5B\u7ad9\uff0c\u5df2\u6253\u5f00\u7f51\u9875\u7248", Toast.LENGTH_SHORT).show();
        } catch (Exception e) {
            Toast.makeText(context, "\u8df3\u8f6c\u5931\u8d25", Toast.LENGTH_SHORT).show();
        }
    }

    static String buildDouyinAppUri(String keyword) {
        return String.format(DOUYIN_APP_SEARCH, encode(keyword));
    }

    static String buildDouyinWebUri(String keyword) {
        return String.format(DOUYIN_WEB_SEARCH, encode(keyword));
    }

    static String buildBilibiliAppUri(String keyword) {
        return String.format(BILIBILI_APP_SEARCH, encode(keyword));
    }

    static String buildBilibiliWebUri(String keyword) {
        return String.format(BILIBILI_WEB_SEARCH, encode(keyword));
    }

    private static void openIqiyiSearch(Context context, String keyword) {
        if (keyword == null || keyword.trim().isEmpty()) return;

        Intent appIntent = new Intent(Intent.ACTION_VIEW, Uri.parse(buildIqiyiAppUri(keyword)));
        appIntent.setPackage(IQIYI_PACKAGE);
        appIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);

        try {
            context.startActivity(appIntent);
            Toast.makeText(context, "\u6b63\u5728\u8df3\u8f6c\u7231\u5947\u827a", Toast.LENGTH_SHORT).show();
            return;
        } catch (Exception ignored) {}

        Intent webIntent = new Intent(Intent.ACTION_VIEW, Uri.parse(buildIqiyiWebUri(keyword)));
        webIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        try {
            context.startActivity(webIntent);
            Toast.makeText(context, "\u672a\u5b89\u88c5\u7231\u5947\u827a\uff0c\u5df2\u6253\u5f00\u7f51\u9875\u7248", Toast.LENGTH_SHORT).show();
        } catch (Exception e) {
            Toast.makeText(context, "\u8df3\u8f6c\u5931\u8d25", Toast.LENGTH_SHORT).show();
        }
    }

    static String buildIqiyiAppUri(String keyword) {
        // 爱奇艺无标准 app scheme，直接走网页搜索
        return buildIqiyiWebUri(keyword);
    }

    static String buildIqiyiWebUri(String keyword) {
        return String.format(IQIYI_WEB_SEARCH, encode(keyword));
    }

    private static String encode(String value) {
        try {
            return URLEncoder.encode(value != null ? value.trim() : "", "UTF-8").replace("+", "%20");
        } catch (UnsupportedEncodingException e) {
            return "";
        }
    }
}