package com.example.carchat.data.local

import android.content.Context
import android.content.SharedPreferences
import android.util.Log
import androidx.security.crypto.EncryptedSharedPreferences
import androidx.security.crypto.MasterKey

object ApiKeyManager {
    private const val PREF_NAME = "carchat_secure_prefs"
    private const val KEY_API_KEY = "api_key"
    private const val KEY_SYSTEM_PROMPT = "system_prompt"
    private const val DEFAULT_SYSTEM_PROMPT = "你是一个简洁的助手。回答尽量简短，直击要点，不要多余的解释。能用一句话说清楚就不要用两句话。"
    private const val KEY_REPLY_STYLE = "reply_style"

    const val KEY_REASONING_DISPLAY_ENABLED: String = "reasoning_display_enabled"

    private const val KEY_TOOL_TRANSPARENCY = "tool_transparency"
    private const val KEY_VIDEO_SEARCH_PLATFORM = "video_search_platform"

    const val PLATFORM_DOUYIN: String = "douyin"

    const val PLATFORM_BILIBILI: String = "bilibili"

    const val PLATFORM_IQIYI: String = "iqiyi"

    @JvmField
    val REPLY_STYLE_NORMAL: String = ReplyStylePromptBuilder.STYLE_NORMAL

    @JvmField
    val REPLY_STYLE_HUMOR: String = ReplyStylePromptBuilder.STYLE_HUMOR

    private const val KEY_AMAP_API_KEY = "amap_api_key"

    @JvmStatic
    fun saveApiKey(context: Context, apiKey: String) {
        prefs(context).edit().putString(KEY_API_KEY, apiKey).apply()
    }

    @JvmStatic
    fun getApiKey(context: Context): String =
        prefs(context).getString(KEY_API_KEY, "") ?: ""

    @JvmStatic
    fun hasApiKey(context: Context): Boolean = getApiKey(context).isNotEmpty()

    @JvmStatic
    fun saveSystemPrompt(context: Context, prompt: String) {
        prefs(context).edit().putString(KEY_SYSTEM_PROMPT, prompt).apply()
    }

    @JvmStatic
    fun getSystemPrompt(context: Context): String =
        prefs(context).getString(KEY_SYSTEM_PROMPT, DEFAULT_SYSTEM_PROMPT) ?: DEFAULT_SYSTEM_PROMPT

    @JvmStatic
    fun resetSystemPrompt(context: Context) {
        saveSystemPrompt(context, DEFAULT_SYSTEM_PROMPT)
    }

    @JvmStatic
    fun getReplyStyle(context: Context): String = try {
        ReplyStylePromptBuilder.normalizeStyle(
            context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
                .getString(KEY_REPLY_STYLE, ReplyStylePromptBuilder.STYLE_NORMAL),
        )
    } catch (e: Exception) {
        ReplyStylePromptBuilder.STYLE_NORMAL
    }

    @JvmStatic
    fun setReplyStyle(context: Context, style: String) {
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .putString(KEY_REPLY_STYLE, ReplyStylePromptBuilder.normalizeStyle(style))
            .apply()
    }

    @JvmStatic
    fun isReasoningDisplayEnabled(context: Context): Boolean = try {
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .getBoolean(KEY_REASONING_DISPLAY_ENABLED, true)
    } catch (e: Exception) {
        true
    }

    @JvmStatic
    fun setReasoningDisplayEnabled(context: Context, enabled: Boolean) {
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit()
            .putBoolean(KEY_REASONING_DISPLAY_ENABLED, enabled)
            .apply()
    }

    @JvmStatic
    fun getToolTransparencyMode(context: Context): String =
        prefs(context).getString(KEY_TOOL_TRANSPARENCY, "smart") ?: "smart"

    @JvmStatic
    fun setToolTransparencyMode(context: Context, mode: String) {
        prefs(context).edit().putString(KEY_TOOL_TRANSPARENCY, mode).apply()
    }

    @JvmStatic
    fun getVideoSearchPlatform(context: Context): String = try {
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .getString(KEY_VIDEO_SEARCH_PLATFORM, PLATFORM_DOUYIN) ?: PLATFORM_DOUYIN
    } catch (e: Exception) {
        PLATFORM_DOUYIN
    }

    @JvmStatic
    fun isBilibiliVideoSearch(context: Context): Boolean =
        PLATFORM_BILIBILI == getVideoSearchPlatform(context)

    @JvmStatic
    fun setVideoSearchPlatform(context: Context, platform: String) {
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
            .edit().putString(KEY_VIDEO_SEARCH_PLATFORM, platform).apply()
    }

    @JvmStatic
    fun getAmapKey(context: Context): String = try {
        securePrefs(context).getString(KEY_AMAP_API_KEY, "") ?: ""
    } catch (e: Exception) {
        Log.e("ApiKeyManager", "getAmapKey failed: " + e.javaClass.simpleName + " " + e.message, e)
        fallbackPrefs(context).getString(KEY_AMAP_API_KEY, "") ?: ""
    }

    @JvmStatic
    fun saveAmapKey(context: Context, key: String) {
        prefs(context).edit().putString(KEY_AMAP_API_KEY, key).apply()
    }

    private fun prefs(context: Context): SharedPreferences = try {
        securePrefs(context)
    } catch (e: Exception) {
        fallbackPrefs(context)
    }

    private fun securePrefs(context: Context): SharedPreferences {
        val masterKey = MasterKey.Builder(context)
            .setKeyScheme(MasterKey.KeyScheme.AES256_GCM)
            .build()
        return EncryptedSharedPreferences.create(
            context,
            PREF_NAME,
            masterKey,
            EncryptedSharedPreferences.PrefKeyEncryptionScheme.AES256_SIV,
            EncryptedSharedPreferences.PrefValueEncryptionScheme.AES256_GCM,
        )
    }

    private fun fallbackPrefs(context: Context): SharedPreferences =
        context.getSharedPreferences(PREF_NAME, Context.MODE_PRIVATE)
}
