package com.example.carchat.ui.common

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import com.example.carchat.data.local.ApiKeyManager
import java.io.UnsupportedEncodingException
import java.net.URLEncoder

object VideoSearchHelper {
    private const val DOUYIN_PACKAGE = "com.ss.android.ugc.aweme.lite"
    private const val DOUYIN_APP_SEARCH = "snssdk2329://search?keyword=%s&type=1"
    private const val DOUYIN_WEB_SEARCH = "https://www.douyin.com/search/%s"
    private const val BILIBILI_PACKAGE = "tv.danmaku.bili"
    private const val BILIBILI_APP_SEARCH = "bilibili://search?keyword=%s"
    private const val BILIBILI_WEB_SEARCH = "https://search.bilibili.com/all?keyword=%s"
    private const val IQIYI_PACKAGE = "com.qiyi.video"
    private const val IQIYI_WEB_SEARCH = "https://so.iqiyi.com/so/q_%s"
    private val SEARCH_VERBS = arrayOf("搜索", "找个", "搜", "找", "查")

    @JvmStatic
    fun extractVideoSearchKeyword(text: String?): String? {
        if (text == null) return null
        val trimmed = text.trim()
        if (trimmed.isEmpty() || !trimmed.contains("视频")) return null

        val hasSearchVerb = SEARCH_VERBS.any { trimmed.contains(it) }
        if (!hasSearchVerb) return null

        var keyword = trimmed
        for (verb in SEARCH_VERBS) {
            keyword = keyword.replace(verb, " ")
        }
        keyword = keyword.replace("视频", " ")
        keyword = keyword
            .replace("帮我", " ")
            .replace("给我", " ")
            .replace("一个", " ")
            .replace("一下", " ")
            .replace("一段", " ")
            .replace("的", " ")
            .replace("个", " ")
            .trim()
            .replace(Regex("\\s+"), " ")

        return keyword.ifEmpty { trimmed }
    }

    @JvmStatic
    fun openVideoSearch(context: Context, keyword: String?) {
        when (ApiKeyManager.getVideoSearchPlatform(context)) {
            ApiKeyManager.PLATFORM_BILIBILI -> openBilibiliSearch(context, keyword)
            ApiKeyManager.PLATFORM_IQIYI -> openIqiyiSearch(context, keyword)
            else -> openDouyinSearch(context, keyword)
        }
    }

    private fun openDouyinSearch(context: Context, keyword: String?) {
        if (keyword.isNullOrBlank()) return

        val appIntent = Intent(Intent.ACTION_VIEW, Uri.parse(buildDouyinAppUri(keyword)))
        appIntent.setPackage(DOUYIN_PACKAGE)
        appIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

        try {
            context.startActivity(appIntent)
            Toast.makeText(context, "正在跳转抖音", Toast.LENGTH_SHORT).show()
            return
        } catch (ignored: Exception) {
        }

        val webIntent = Intent(Intent.ACTION_VIEW, Uri.parse(buildDouyinWebUri(keyword)))
        webIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        try {
            context.startActivity(webIntent)
            Toast.makeText(context, "未安装抖音，已打开网页版", Toast.LENGTH_SHORT).show()
        } catch (e: Exception) {
            Toast.makeText(context, "跳转失败", Toast.LENGTH_SHORT).show()
        }
    }

    private fun openBilibiliSearch(context: Context, keyword: String?) {
        if (keyword.isNullOrBlank()) return

        val appIntent = Intent(Intent.ACTION_VIEW, Uri.parse(buildBilibiliAppUri(keyword)))
        appIntent.setPackage(BILIBILI_PACKAGE)
        appIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

        try {
            context.startActivity(appIntent)
            Toast.makeText(context, "正在跳转B站", Toast.LENGTH_SHORT).show()
            return
        } catch (ignored: Exception) {
        }

        val webIntent = Intent(Intent.ACTION_VIEW, Uri.parse(buildBilibiliWebUri(keyword)))
        webIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        try {
            context.startActivity(webIntent)
            Toast.makeText(context, "未安装B站，已打开网页版", Toast.LENGTH_SHORT).show()
        } catch (e: Exception) {
            Toast.makeText(context, "跳转失败", Toast.LENGTH_SHORT).show()
        }
    }

    @JvmStatic
    fun buildDouyinAppUri(keyword: String?): String {
        return String.format(DOUYIN_APP_SEARCH, encode(keyword))
    }

    @JvmStatic
    fun buildDouyinWebUri(keyword: String?): String {
        return String.format(DOUYIN_WEB_SEARCH, encode(keyword))
    }

    @JvmStatic
    fun buildBilibiliAppUri(keyword: String?): String {
        return String.format(BILIBILI_APP_SEARCH, encode(keyword))
    }

    @JvmStatic
    fun buildBilibiliWebUri(keyword: String?): String {
        return String.format(BILIBILI_WEB_SEARCH, encode(keyword))
    }

    private fun openIqiyiSearch(context: Context, keyword: String?) {
        if (keyword.isNullOrBlank()) return

        val appIntent = Intent(Intent.ACTION_VIEW, Uri.parse(buildIqiyiAppUri(keyword)))
        appIntent.setPackage(IQIYI_PACKAGE)
        appIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

        try {
            context.startActivity(appIntent)
            Toast.makeText(context, "正在跳转爱奇艺", Toast.LENGTH_SHORT).show()
            return
        } catch (ignored: Exception) {
        }

        val webIntent = Intent(Intent.ACTION_VIEW, Uri.parse(buildIqiyiWebUri(keyword)))
        webIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        try {
            context.startActivity(webIntent)
            Toast.makeText(context, "未安装爱奇艺，已打开网页版", Toast.LENGTH_SHORT).show()
        } catch (e: Exception) {
            Toast.makeText(context, "跳转失败", Toast.LENGTH_SHORT).show()
        }
    }

    @JvmStatic
    fun buildIqiyiAppUri(keyword: String?): String {
        // 爱奇艺无标准 app scheme，直接走网页搜索
        return buildIqiyiWebUri(keyword)
    }

    @JvmStatic
    fun buildIqiyiWebUri(keyword: String?): String {
        return String.format(IQIYI_WEB_SEARCH, encode(keyword))
    }

    private fun encode(value: String?): String {
        return try {
            URLEncoder.encode(value?.trim() ?: "", "UTF-8").replace("+", "%20")
        } catch (e: UnsupportedEncodingException) {
            ""
        }
    }
}
