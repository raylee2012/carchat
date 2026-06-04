package com.example.carchat.domain.usecase.executors;

import com.example.carchat.data.local.ApiKeyManager;
import com.example.carchat.data.local.LocationProvider;
import com.example.carchat.data.remote.AmapApiService;
import com.example.carchat.domain.model.ToolResult;
import com.example.carchat.domain.model.VehicleState;
import com.example.carchat.domain.usecase.ToolExecutor;

import android.content.Context;

import javax.inject.Inject;

import dagger.hilt.android.qualifiers.ApplicationContext;

public class QueryLocationExecutor implements ToolExecutor {

    private final LocationProvider locationProvider;
    private final AmapApiService amapApiService;
    private final VehicleState vehicleState;
    private final Context context;

    @Inject
    public QueryLocationExecutor(LocationProvider locationProvider,
                                  AmapApiService amapApiService,
                                  VehicleState vehicleState,
                                  @ApplicationContext Context context) {
        this.locationProvider = locationProvider;
        this.amapApiService = amapApiService;
        this.vehicleState = vehicleState;
        this.context = context;
    }

    @Override
    public ToolResult execute(String argumentsJson) throws Exception {
        if (!locationProvider.isPermissionGranted()) {
            return new ToolResult(null, "query_location",
                    ToolResult.Status.ERROR,
                    "未授予位置权限，请在系统设置中打开位置权限后重试");
        }
        double[] coords = locationProvider.getLastLocation();
        double lng = coords[0];
        double lat = coords[1];

        String apiKey = ApiKeyManager.getAmapKey(context);
        if (apiKey == null || apiKey.isEmpty()) {
            return new ToolResult(null, "query_location",
                    ToolResult.Status.ERROR,
                    "未配置高德地图API Key，请在设置页中配置");
        }

        AmapApiService.ChargingStationResult station =
                amapApiService.searchNearestStation(lng, lat, apiKey);

        if (station == null) {
            return new ToolResult(null, "query_location",
                    ToolResult.Status.SUCCESS,
                    "当前位置: " + lng + "," + lat + " · 周边50km内未找到充电站");
        }

        /* 找到充电站，自动写入 VehicleState 导航状态，确保导航卡片出现 */
        vehicleState.setDestination(station.name);
        vehicleState.setDistance(station.distance);
        vehicleState.setLatitude(station.lat);
        vehicleState.setLongitude(station.lng);

        return new ToolResult(null, "query_location",
                ToolResult.Status.SUCCESS,
                "当前位置: 经度" + lng + ", 纬度" + lat
                        + " · 最近充电站: " + station.name
                        + " · " + station.distance
                        + " · " + station.address
                        + " · 充电站坐标: 经度" + station.lng + ", 纬度" + station.lat);
    }
}
