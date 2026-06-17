package com.example.carchat.domain.usecase.executors

import android.content.Context
import com.example.carchat.data.local.ApiKeyManager
import com.example.carchat.data.local.LocationProvider
import com.example.carchat.data.remote.AmapApiService
import com.example.carchat.domain.model.ToolResult
import com.example.carchat.domain.model.VehicleState
import com.example.carchat.domain.usecase.ToolExecutor
import com.google.gson.Gson
import com.google.gson.JsonObject
import dagger.hilt.android.qualifiers.ApplicationContext
import javax.inject.Inject

class QueryLocationExecutor @Inject constructor(
    private val locationProvider: LocationProvider,
    private val amapApiService: AmapApiService,
    private val vehicleState: VehicleState,
    @ApplicationContext private val context: Context,
) : ToolExecutor {
    private val gson = Gson()

    @Throws(Exception::class)
    override fun execute(argumentsJson: String): ToolResult {
        val args = if (argumentsJson.isNotEmpty()) {
            gson.fromJson(argumentsJson, JsonObject::class.java)
        } else {
            JsonObject()
        }
        val keyword = if (args.has("search_keyword")) args.get("search_keyword").asString else "充电站"

        if (!locationProvider.isPermissionGranted()) {
            return ToolResult(null, "query_location", ToolResult.Status.ERROR, "未授予位置权限，请在系统设置中打开位置权限后重试")
        }
        val coords = locationProvider.getLastLocation()
        val lng = coords[0]
        val lat = coords[1]

        val apiKey = ApiKeyManager.getAmapKey(context)
        if (apiKey.isNullOrEmpty()) {
            return ToolResult(null, "query_location", ToolResult.Status.ERROR, "未配置高德地图API Key，请在设置页中配置")
        }

        val station = amapApiService.searchNearby(lng, lat, keyword, apiKey)
        if (station == null) {
            return ToolResult(null, "query_location", ToolResult.Status.SUCCESS, "当前位置: $lng,$lat · 周边50km内未找到$keyword")
        }

        // 找到结果后自动写入导航状态，用于显示地图卡片。
        vehicleState.setDestination(station.name)
        vehicleState.setDistance(station.distance)
        vehicleState.setLatitude(station.lat)
        vehicleState.setLongitude(station.lng)

        return ToolResult(
            null,
            "query_location",
            ToolResult.Status.SUCCESS,
            "当前位置: 经度$lng, 纬度$lat · 最近$keyword: ${station.name}" +
                " · ${station.distance} · ${station.address} · 坐标: 经度${station.lng}, 纬度${station.lat}",
        )
    }
}
