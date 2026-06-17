package com.example.carchat.ui.common

import android.content.Context
import android.content.Intent
import android.net.Uri
import android.widget.Toast
import java.io.UnsupportedEncodingException
import java.net.URLEncoder

object NavigationHelper {
    private const val AMAP_PACKAGE = "com.autonavi.minimap"
    private const val AMAP_URI = "amapuri://route/plan?dlat=%s&dlon=%s&dname=%s&dev=0&t=0"
    private const val AMAP_WEB = "https://uri.amap.com/navigation?to=%s,%s,%s"

    @JvmStatic
    fun startNavigation(context: Context, destination: String?, lat: Double, lon: Double) {
        val appIntent = Intent(Intent.ACTION_VIEW, Uri.parse(buildAmapAppUri(destination, lat, lon)))
        appIntent.setPackage(AMAP_PACKAGE)
        appIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)

        try {
            context.startActivity(appIntent)
            Toast.makeText(context, "正在跳转高德导航", Toast.LENGTH_SHORT).show()
            return
        } catch (ignored: Exception) {
            // Fall back to the web URL only when the native AMap intent cannot be started.
        }

        val webIntent = Intent(Intent.ACTION_VIEW, Uri.parse(buildAmapWebUri(destination, lat, lon)))
        webIntent.addFlags(Intent.FLAG_ACTIVITY_NEW_TASK)
        try {
            context.startActivity(webIntent)
            Toast.makeText(context, "未安装高德地图，已打开网页版", Toast.LENGTH_SHORT).show()
        } catch (e: Exception) {
            Toast.makeText(context, "导航启动失败", Toast.LENGTH_SHORT).show()
        }
    }

    @JvmStatic
    fun buildAmapAppUri(destination: String?, lat: Double, lon: Double): String {
        return String.format(
            AMAP_URI,
            lat.toString(),
            lon.toString(),
            encode(destination),
        )
    }

    @JvmStatic
    fun buildAmapWebUri(destination: String?, lat: Double, lon: Double): String {
        return String.format(
            AMAP_WEB,
            lon.toString(),
            lat.toString(),
            encode(destination),
        )
    }

    private fun encode(value: String?): String {
        return try {
            URLEncoder.encode(value ?: "", "UTF-8").replace("+", "%20")
        } catch (e: UnsupportedEncodingException) {
            ""
        }
    }
}
