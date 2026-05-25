package com.example.carchat.di;

import com.example.carchat.data.local.ToolRegistry;
import com.example.carchat.domain.model.Tool;
import com.example.carchat.domain.usecase.ToolDefinition;
import com.example.carchat.domain.usecase.executors.QueryAcStatusExecutor;
import com.example.carchat.domain.usecase.executors.QueryVehicleStatusExecutor;
import com.example.carchat.domain.usecase.executors.VehicleAcControlExecutor;

import dagger.Module;
import dagger.Provides;
import dagger.hilt.InstallIn;
import dagger.hilt.components.SingletonComponent;

import javax.inject.Singleton;

@Module
@InstallIn(SingletonComponent.class)
public class ToolModule {

    @Provides
    @Singleton
    ToolRegistry provideToolRegistry(
            QueryAcStatusExecutor queryAcStatus,
            QueryVehicleStatusExecutor queryVehicleStatus,
            VehicleAcControlExecutor vehicleAcControl
    ) {
        ToolRegistry registry = new ToolRegistry();

        registry.register(new ToolDefinition(
            "query_ac_status",
            "查询车辆空调当前状态，包括开关、温度、模式、风量",
            "{\"type\":\"object\",\"properties\":{}}",
            Tool.Sensitivity.LOW, Tool.Mode.SILENT,
            "空调: {on}, 温度{temperature}°C, 模式{mode}, 风量{fan_speed}",
            null, queryAcStatus));

        registry.register(new ToolDefinition(
            "query_vehicle_status",
            "查询车辆综合状态，包括电量、续航、胎压、车门锁",
            "{\"type\":\"object\",\"properties\":{}}",
            Tool.Sensitivity.LOW, Tool.Mode.SILENT,
            "电量{battery}%, 续航{range}km, 胎压{tire_pressure}, 车门{door_lock}",
            null, queryVehicleStatus));

        registry.register(new ToolDefinition(
            "vehicle_ac_control",
            "控制车辆空调，包括开关、温度、模式、风量档位",
            "{\"type\":\"object\",\"properties\":{\"on\":{\"type\":\"boolean\"},\"temperature\":{\"type\":\"integer\",\"minimum\":16,\"maximum\":30},\"mode\":{\"type\":\"string\",\"enum\":[\"cooling\",\"heating\",\"ventilation\",\"auto\"]},\"fan_speed\":{\"type\":\"integer\",\"minimum\":1,\"maximum\":7}}}",
            Tool.Sensitivity.HIGH, Tool.Mode.VISIBLE,
            null, null, vehicleAcControl));

        return registry;
    }
}
