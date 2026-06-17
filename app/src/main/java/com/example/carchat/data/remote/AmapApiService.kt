package com.example.carchat.data.remote

import android.util.Log
import com.google.gson.Gson
import com.google.gson.JsonObject
import java.io.IOException
import java.net.URLEncoder
import java.util.concurrent.TimeUnit
import javax.inject.Inject
import javax.inject.Singleton
import okhttp3.OkHttpClient
import okhttp3.Request

@Singleton
class AmapApiService @Inject constructor() {
    private val client = OkHttpClient.Builder()
        .connectTimeout(10, TimeUnit.SECONDS)
        .readTimeout(10, TimeUnit.SECONDS)
        .build()

    private val gson = Gson()

    fun searchNearby(lng: Double, lat: Double, keyword: String, apiKey: String): SearchResult? {
        val encodedKeyword = try {
            URLEncoder.encode(keyword, "UTF-8")
        } catch (e: Exception) {
            keyword
        }
        val url = BASE_URL + "?key=" + apiKey +
            "&location=" + lng + "," + lat +
            "&keywords=" + encodedKeyword +
            "&radius=50000&coordsys=gps&sortrule=distance"

        val request = Request.Builder().url(url).get().build()
        return try {
            client.newCall(request).execute().use { response ->
                if (!response.isSuccessful) {
                    Log.w(TAG, "searchNearby response not successful: code=" + response.code)
                    return null
                }
                val responseBody = response.body
                if (responseBody == null) {
                    Log.w(TAG, "searchNearby response body is null")
                    return null
                }
                val body = responseBody.string()
                Log.d(TAG, "searchNearby response body: " + if (body.length > 200) body.substring(0, 200) + "..." else body)
                val root = gson.fromJson(body, JsonObject::class.java)
                if (root == null) {
                    Log.w(TAG, "searchNearby parse failed: root=null")
                    return null
                }
                val statusStr = getJsonString(root, "status")
                if (statusStr != "1") {
                    Log.w(TAG, "searchNearby status=" + statusStr + " info=" + getJsonString(root, "info"))
                    return null
                }
                val pois = root.getAsJsonArray("pois")
                if (pois == null || pois.size() == 0) {
                    Log.w(TAG, "searchNearby pois empty or null, count=" + (pois?.size() ?: "null"))
                    return null
                }
                val poi = pois[0].asJsonObject
                val name = getJsonString(poi, "name")
                val address = getJsonString(poi, "address")
                val distance = getJsonString(poi, "distance")
                val location = getJsonString(poi, "location")
                if (name == null || distance == null) {
                    Log.w(TAG, "searchNearby poi missing fields: name=" + name + " distance=" + distance)
                    return null
                }
                var stationLng = lng
                var stationLat = lat
                if (location != null && location.contains(",")) {
                    val parts = location.split(",")
                    try {
                        stationLng = parts[0].toDouble()
                        stationLat = parts[1].toDouble()
                    } catch (ignored: NumberFormatException) {
                    }
                }
                val distMeters = try {
                    distance.toInt()
                } catch (ignored: NumberFormatException) {
                    0
                }
                val distText = if (distMeters >= 1000) {
                    String.format("%.1fkm", distMeters / 1000.0)
                } else {
                    distMeters.toString() + "m"
                }
                SearchResult(name, address ?: "", distText, stationLng, stationLat)
            }
        } catch (e: IOException) {
            Log.e(TAG, "searchNearby error", e)
            null
        }
    }

    data class SearchResult(
        @JvmField val name: String,
        @JvmField val address: String,
        @JvmField val distance: String,
        @JvmField val lng: Double,
        @JvmField val lat: Double,
    )

    companion object {
        private const val TAG = "AmapApiService"
        private const val BASE_URL = "https://restapi.amap.com/v3/place/around"

        private fun getJsonString(obj: JsonObject?, key: String): String? {
            if (obj == null || !obj.has(key) || obj.get(key).isJsonNull) return null
            if (!obj.get(key).isJsonPrimitive) return null
            return obj.get(key).asString
        }
    }
}
