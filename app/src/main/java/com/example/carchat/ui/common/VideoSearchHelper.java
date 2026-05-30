package com.example.carchat.ui.common;

import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.widget.Toast;

public class VideoSearchHelper {

    private static final String DOUYIN_PACKAGE = "com.ss.android.ugc.aweme";
    private static final String DOUYIN_WEB_SEARCH = "https://www.douyin.com/search/";
    private static final String[] SEARCH_VERBS = {"搜索", "找个", "搜", "找", "查"};

    public static String extractVideoSearchKeyword(String text) {
        if (text == null) return null;
        String trimmed = text.trim();
        if (trimmed.isEmpty() || !trimmed.contains("视频")) return null;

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
        keyword = keyword.replace("视频", " ");
        keyword = keyword
            .replace("帮我", " ")
            .replace("给我", " ")
            .replace("一个", " ")
            .replace("一下", " ")
            .replace("一段", " ")
            .replace("的", " ")
            .replace("个", " ")
            .trim()
            .replaceAll("\\s+", " ");

        return keyword.isEmpty() ? trimmed : keyword;
    }

    public static void openDouyinSearch(Context context, String keyword) {
        if (keyword == null || keyword.trim().isEmpty()) {
            return;
        }

        String encoded = keyword.trim();
        try {
            encoded = java.net.URLEncoder.encode(encoded, "UTF-8");
        } catch (java.io.UnsupportedEncodingException ignored) {}

        Intent intent = new Intent(Intent.ACTION_MAIN);
        intent.addCategory(Intent.CATEGORY_LAUNCHER);
        intent.setPackage(DOUYIN_PACKAGE);
        intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);

        if (intent.resolveActivity(context.getPackageManager()) != null) {
            Toast.makeText(context, "正在跳转抖音", Toast.LENGTH_SHORT).show();
        } else {
            intent = new Intent(Intent.ACTION_VIEW,
                Uri.parse(DOUYIN_WEB_SEARCH + encoded));
            intent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
            Toast.makeText(context, "未安装抖音，已打开网页版", Toast.LENGTH_SHORT).show();
        }

        try {
            context.startActivity(intent);
        } catch (Exception e) {
            Toast.makeText(context, "跳转失败", Toast.LENGTH_SHORT).show();
        }
    }
}
