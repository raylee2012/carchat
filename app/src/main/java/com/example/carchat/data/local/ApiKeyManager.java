package com.example.carchat.data.local;

import android.content.Context;
import android.content.SharedPreferences;
import android.util.Log;

import androidx.security.crypto.EncryptedSharedPreferences;
import androidx.security.crypto.MasterKey;

public class ApiKeyManager {
    private static final String PREF_NAME = "carchat_secure_prefs";
    private static final String KEY_API_KEY = "api_key";
    private static final String KEY_SYSTEM_PROMPT = "system_prompt";
    private static final String DEFAULT_SYSTEM_PROMPT = "你是一个简洁的助手。回答尽量简短，直击要点，不要多余的解释。能用一句话说清楚就不要用两句话。";
    private static final String KEY_REPLY_STYLE = "reply_style";
    public static final String KEY_REASONING_DISPLAY_ENABLED = "reasoning_display_enabled";
    private static final String KEY_TOOL_TRANSPARENCY = "tool_transparency";
    private static final String KEY_VIDEO_SEARCH_PLATFORM = "video_search_platform";
    public static final String PLATFORM_DOUYIN = "douyin";
    public static final String PLATFORM_BILIBILI = "bilibili";
    public static final String PLATFORM_IQIYI = "iqiyi";
    public static final String REPLY_STYLE_NORMAL = ReplyStylePromptBuilder.STYLE_NORMAL;
    public static final String REPLY_STYLE_HUMOR = ReplyStylePromptBuilder.STYLE_HUMOR;
    private static final String KEY_AMAP_API_KEY = "amap_api_key";

    public static void saveApiKey(Context context, String apiKey) {
        try {
            MasterKey masterKey = new MasterKey.Builder(context)
                .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                .build();
            SharedPreferences prefs = EncryptedSharedPreferences.create(
                context,
                PREF_NAME,
                masterKey,
                EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
            );
            prefs.edit().putString(KEY_API_KEY, apiKey).apply();
        } catch (Exception e) {
            context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
                .edit().putString(KEY_API_KEY, apiKey).apply();
        }
    }

    public static String getApiKey(Context context) {
        try {
            MasterKey masterKey = new MasterKey.Builder(context)
                .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                .build();
            SharedPreferences prefs = EncryptedSharedPreferences.create(
                context,
                PREF_NAME,
                masterKey,
                EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
            );
            return prefs.getString(KEY_API_KEY, "");
        } catch (Exception e) {
            return context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
                .getString(KEY_API_KEY, "");
        }
    }

    public static boolean hasApiKey(Context context) {
        return !getApiKey(context).isEmpty();
    }

    public static void saveSystemPrompt(Context context, String prompt) {
        try {
            MasterKey masterKey = new MasterKey.Builder(context)
                .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                .build();
            SharedPreferences prefs = EncryptedSharedPreferences.create(
                context,
                PREF_NAME,
                masterKey,
                EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
            );
            prefs.edit().putString(KEY_SYSTEM_PROMPT, prompt).apply();
        } catch (Exception e) {
            context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
                .edit().putString(KEY_SYSTEM_PROMPT, prompt).apply();
        }
    }

    public static String getSystemPrompt(Context context) {
        try {
            MasterKey masterKey = new MasterKey.Builder(context)
                .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                .build();
            SharedPreferences prefs = EncryptedSharedPreferences.create(
                context,
                PREF_NAME,
                masterKey,
                EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
            );
            return prefs.getString(KEY_SYSTEM_PROMPT, DEFAULT_SYSTEM_PROMPT);
        } catch (Exception e) {
            return context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
                .getString(KEY_SYSTEM_PROMPT, DEFAULT_SYSTEM_PROMPT);
        }
    }

    public static void resetSystemPrompt(Context context) {
        saveSystemPrompt(context, DEFAULT_SYSTEM_PROMPT);
    }

    public static String getReplyStyle(Context context) {
        try {
            return ReplyStylePromptBuilder.normalizeStyle(context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
                .getString(KEY_REPLY_STYLE, ReplyStylePromptBuilder.STYLE_NORMAL));
        } catch (Exception e) {
            return ReplyStylePromptBuilder.STYLE_NORMAL;
        }
    }

    public static void setReplyStyle(Context context, String style) {
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_REPLY_STYLE, ReplyStylePromptBuilder.normalizeStyle(style))
            .apply();
    }

    public static boolean isReasoningDisplayEnabled(Context context) {
        try {
            return context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
                .getBoolean(KEY_REASONING_DISPLAY_ENABLED, true);
        } catch (Exception e) {
            return true;
        }
    }

    public static void setReasoningDisplayEnabled(Context context, boolean enabled) {
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_REASONING_DISPLAY_ENABLED, enabled)
            .apply();
    }

    public static String getToolTransparencyMode(Context context) {
        try {
            MasterKey masterKey = new MasterKey.Builder(context)
                .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                .build();
            SharedPreferences prefs = EncryptedSharedPreferences.create(
                context,
                PREF_NAME,
                masterKey,
                EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
            );
            return prefs.getString(KEY_TOOL_TRANSPARENCY, "smart");
        } catch (Exception e) {
            return context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
                .getString(KEY_TOOL_TRANSPARENCY, "smart");
        }
    }

    public static void setToolTransparencyMode(Context context, String mode) {
        try {
            MasterKey masterKey = new MasterKey.Builder(context)
                .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                .build();
            SharedPreferences prefs = EncryptedSharedPreferences.create(
                context,
                PREF_NAME,
                masterKey,
                EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
            );
            prefs.edit().putString(KEY_TOOL_TRANSPARENCY, mode).apply();
        } catch (Exception e) {
            context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
                .edit().putString(KEY_TOOL_TRANSPARENCY, mode).apply();
        }
    }

    /* 获取视频搜索平台: douyin(默认) / bilibili / kuaishou / iqiyi */
    public static String getVideoSearchPlatform(Context context) {
        try {
            return context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
                .getString(KEY_VIDEO_SEARCH_PLATFORM, PLATFORM_DOUYIN);
        } catch (Exception e) {
            return PLATFORM_DOUYIN;
        }
    }

    public static boolean isBilibiliVideoSearch(Context context) {
        return PLATFORM_BILIBILI.equals(getVideoSearchPlatform(context));
    }

    public static void setVideoSearchPlatform(Context context, String platform) {
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit().putString(KEY_VIDEO_SEARCH_PLATFORM, platform).apply();
    }

    /* 高德地图 API Key */
    public static String getAmapKey(Context context) {
        try {
            MasterKey masterKey = new MasterKey.Builder(context)
                .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                .build();
            SharedPreferences prefs = EncryptedSharedPreferences.create(
                context, PREF_NAME, masterKey,
                EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
            );
            return prefs.getString(KEY_AMAP_API_KEY, "");
        } catch (Exception e) {
            Log.e("ApiKeyManager", "getAmapKey failed: " + e.getClass().getSimpleName()
                + " " + e.getMessage(), e);
            return context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
                .getString(KEY_AMAP_API_KEY, "");
        }
    }

    public static void saveAmapKey(Context context, String key) {
        try {
            MasterKey masterKey = new MasterKey.Builder(context)
                .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
                .build();
            SharedPreferences prefs = EncryptedSharedPreferences.create(
                context, PREF_NAME, masterKey,
                EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
                EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM
            );
            prefs.edit().putString(KEY_AMAP_API_KEY, key).apply();
        } catch (Exception e) {
            context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
                .edit().putString(KEY_AMAP_API_KEY, key).apply();
        }
    }
}
