package com.example.carchat.domain.usecase.executors

import com.example.carchat.domain.model.ToolResult
import com.example.carchat.domain.model.VehicleState
import com.example.carchat.domain.usecase.ToolExecutor
import com.google.gson.JsonParser
import javax.inject.Inject

class NavigationExecutor @Inject constructor(
    private val vehicleState: VehicleState,
) : ToolExecutor {
    override fun execute(argumentsJson: String): ToolResult {
        return try {
            val args = JsonParser.parseString(argumentsJson).asJsonObject
            val action = if (args.has("action")) args.get("action").asString else "start"

            if (action == "stop") {
                val wasGoing = vehicleState.getDestination()
                vehicleState.setDestination(null)
                vehicleState.setDistance(null)
                vehicleState.setEta(null)
                if (!wasGoing.isNullOrEmpty()) {
                    return ToolResult(null, "navigation", ToolResult.Status.SUCCESS, "已停止导航到$wasGoing")
                }
                return ToolResult(null, "navigation", ToolResult.Status.SUCCESS, "导航未开启")
            }

            val destination = if (args.has("destination") && !args.get("destination").isJsonNull) {
                args.get("destination").asString
            } else {
                null
            }
            val distance = if (args.has("distance") && !args.get("distance").isJsonNull) {
                args.get("distance").asString
            } else {
                null
            }
            val eta = if (args.has("eta") && !args.get("eta").isJsonNull) {
                args.get("eta").asString
            } else {
                null
            }

            destination?.let { vehicleState.setDestination(it) }
            distance?.let { vehicleState.setDistance(it) }
            eta?.let { vehicleState.setEta(it) }
            if (args.has("lat") && !args.get("lat").isJsonNull && args.has("lon") && !args.get("lon").isJsonNull) {
                var lat = args.get("lat").asDouble
                var lon = args.get("lon").asDouble
                // 自动修正 LLM 可能搞反的经纬度：纬度 -90~90，经度 -180~180。
                if (lat > 90 && lon <= 90) {
                    val tmp = lat
                    lat = lon
                    lon = tmp
                }
                if (lat in -90.0..90.0 && lon in -180.0..180.0) {
                    vehicleState.setLatitude(lat)
                    vehicleState.setLongitude(lon)
                }
            }

            val result = StringBuilder()
            result.append("已设置导航到").append(vehicleState.getDestination())
            if (vehicleState.hasCoordinates()) {
                result.append("，坐标已记录")
            } else {
                val dist = vehicleState.getDistance() ?: "5.8km"
                val time = vehicleState.getEta() ?: "15min"
                result.append("，距离").append(dist)
                    .append("，预计").append(time)
            }

            if (vehicleState.getBattery() < 25) {
                result.append("\n\n警告：电量仅")
                    .append(vehicleState.getBattery()).append("%，建议先充电。")
            }

            ToolResult(null, "navigation", ToolResult.Status.SUCCESS, result.toString())
        } catch (e: Exception) {
            ToolResult(null, "navigation", ToolResult.Status.ERROR, "导航失败: ${e.message}")
        }
    }
}
