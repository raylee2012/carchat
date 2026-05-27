package com.example.carchat.di;

import com.example.carchat.data.local.ToolRegistry;
import com.example.carchat.domain.model.Tool;
import com.example.carchat.domain.usecase.ToolDefinition;
import com.example.carchat.domain.usecase.executors.QueryAcStatusExecutor;
import com.example.carchat.domain.usecase.executors.QueryBatteryStatusExecutor;
import com.example.carchat.domain.usecase.executors.QueryRangeStatusExecutor;
import com.example.carchat.domain.usecase.executors.QueryTireStatusExecutor;
import com.example.carchat.domain.usecase.executors.QueryDoorStatusExecutor;
import com.example.carchat.domain.usecase.executors.QueryWindowStatusExecutor;
import com.example.carchat.domain.usecase.executors.QuerySeatStatusExecutor;
import com.example.carchat.domain.usecase.executors.QueryWiperStatusExecutor;
import com.example.carchat.domain.usecase.executors.QueryLightStatusExecutor;
import com.example.carchat.domain.usecase.executors.QueryMirrorStatusExecutor;
import com.example.carchat.domain.usecase.executors.VehicleAcControlExecutor;
import com.example.carchat.domain.usecase.executors.DoorControlExecutor;
import com.example.carchat.domain.usecase.executors.WindowControlExecutor;
import com.example.carchat.domain.usecase.executors.SeatControlExecutor;
import com.example.carchat.domain.usecase.executors.WiperControlExecutor;
import com.example.carchat.domain.usecase.executors.LightControlExecutor;
import com.example.carchat.domain.usecase.executors.MirrorControlExecutor;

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
            QueryBatteryStatusExecutor queryBattery,
            QueryRangeStatusExecutor queryRange,
            QueryTireStatusExecutor queryTire,
            QueryDoorStatusExecutor queryDoor,
            QueryWindowStatusExecutor queryWindow,
            QuerySeatStatusExecutor querySeat,
            QueryWiperStatusExecutor queryWiper,
            QueryLightStatusExecutor queryLight,
            QueryMirrorStatusExecutor queryMirror,
            VehicleAcControlExecutor vehicleAcControl,
            DoorControlExecutor doorControl,
            WindowControlExecutor windowControl,
            SeatControlExecutor seatControl,
            WiperControlExecutor wiperControl,
            LightControlExecutor lightControl,
            MirrorControlExecutor mirrorControl
    ) {
        ToolRegistry registry = new ToolRegistry();

        registry.register(new ToolDefinition(
            "query_ac_status",
            "???????????????????????????????????????,
            "{\"type\":\"object\",\"properties\":{}}",
            Tool.Sensitivity.LOW, Tool.Mode.SILENT,
            "???: {on}, ???{temperature}?C, ???{mode}, ???{fan_speed}",
            null, queryAcStatus));

        registry.register(new ToolDefinition(
            "vehicle_ac_control",
            "???????????????????????????????????,
            "{\"type\":\"object\",\"properties\":{\"on\":{\"type\":\"boolean\"},\"temperature\":{\"type\":\"integer\",\"minimum\":16,\"maximum\":30},\"mode\":{\"type\":\"string\",\"enum\":[\"cooling\",\"heating\",\"ventilation\",\"auto\"]},\"fan_speed\":{\"type\":\"integer\",\"minimum\":1,\"maximum\":7}}}",
            Tool.Sensitivity.LOW, Tool.Mode.SILENT,
            null, null, vehicleAcControl));

        registry.register(new ToolDefinition(
            "query_battery_status",
            "??????????????,
            "{\"type\":\"object\",\"properties\":{}}",
            Tool.Sensitivity.LOW, Tool.Mode.SILENT,
            null, null, queryBattery));

        registry.register(new ToolDefinition(
            "query_range_status",
            "????????????",
            "{\"type\":\"object\",\"properties\":{}}",
            Tool.Sensitivity.LOW, Tool.Mode.SILENT,
            null, null, queryRange));

        registry.register(new ToolDefinition(
            "query_tire_status",
            "????????????",
            "{\"type\":\"object\",\"properties\":{}}",
            Tool.Sensitivity.LOW, Tool.Mode.SILENT,
            null, null, queryTire));

        registry.register(new ToolDefinition(
            "query_door_status",
            "?????????????,
            "{\"type\":\"object\",\"properties\":{}}",
            Tool.Sensitivity.LOW, Tool.Mode.SILENT,
            null, null, queryDoor));

        registry.register(new ToolDefinition(
            "query_window_status",
            "?????????????,
            "{\"type\":\"object\",\"properties\":{}}",
            Tool.Sensitivity.LOW, Tool.Mode.SILENT,
            null, null, queryWindow));

        registry.register(new ToolDefinition(
            "query_seat_status",
            "?????????????????,
            "{\"type\":\"object\",\"properties\":{}}",
            Tool.Sensitivity.LOW, Tool.Mode.SILENT,
            null, null, querySeat));

        registry.register(new ToolDefinition(
            "query_wiper_status",
            "?????????????,
            "{\"type\":\"object\",\"properties\":{}}",
            Tool.Sensitivity.LOW, Tool.Mode.SILENT,
            null, null, queryWiper));

        registry.register(new ToolDefinition(
            "query_light_status",
            "?????????????,
            "{\"type\":\"object\",\"properties\":{}}",
            Tool.Sensitivity.LOW, Tool.Mode.SILENT,
            null, null, queryLight));

        registry.register(new ToolDefinition(
            "query_mirror_status",
            "???????????????????,
            "{\"type\":\"object\",\"properties\":{}}",
            Tool.Sensitivity.LOW, Tool.Mode.SILENT,
            null, null, queryMirror));

        registry.register(new ToolDefinition(
            "door_control",
            "?????????/???",
            "{\"type\":\"object\",\"properties\":{\"position\":{\"type\":\"string\",\"enum\":[\"driver\",\"passenger\",\"rear_left\",\"rear_right\",\"all\"]},\"action\":{\"type\":\"string\",\"enum\":[\"lock\",\"unlock\"]}},\"required\":[\"position\",\"action\"]}",
            Tool.Sensitivity.LOW, Tool.Mode.SILENT,
            null, null, doorControl));

        registry.register(new ToolDefinition(
            "window_control",
            "???????????????,
            "{\"type\":\"object\",\"properties\":{\"position\":{\"type\":\"string\",\"enum\":[\"front_left\",\"front_right\",\"rear_left\",\"rear_right\",\"all\"]},\"action\":{\"type\":\"string\",\"enum\":[\"open\",\"close\"]},\"percentage\":{\"type\":\"integer\",\"minimum\":0,\"maximum\":100}},\"required\":[\"position\",\"action\"]}",
            Tool.Sensitivity.LOW, Tool.Mode.SILENT,
            null, null, windowControl));

        registry.register(new ToolDefinition(
            "seat_control",
            "?????????/???/???",
            "{\"type\":\"object\",\"properties\":{\"position\":{\"type\":\"string\",\"enum\":[\"driver\",\"passenger\"]},\"action\":{\"type\":\"string\",\"enum\":[\"heating\",\"cooling\",\"move_forward\",\"move_back\"]},\"value\":{\"type\":\"integer\",\"minimum\":0,\"maximum\":3}},\"required\":[\"position\",\"action\"]}",
            Tool.Sensitivity.LOW, Tool.Mode.SILENT,
            null, null, seatControl));

        registry.register(new ToolDefinition(
            "wiper_control",
            "????????????",
            "{\"type\":\"object\",\"properties\":{\"position\":{\"type\":\"string\",\"enum\":[\"front\",\"rear\"]},\"action\":{\"type\":\"string\",\"enum\":[\"off\",\"low\",\"high\",\"auto\"]}},\"required\":[\"position\",\"action\"]}",
            Tool.Sensitivity.LOW, Tool.Mode.SILENT,
            null, null, wiperControl));

        registry.register(new ToolDefinition(
            "light_control",
            "??????????,
            "{\"type\":\"object\",\"properties\":{\"light\":{\"type\":\"string\",\"enum\":[\"low_beam\",\"high_beam\",\"fog\",\"position_lamp\",\"interior\",\"hazard\"]},\"action\":{\"type\":\"string\",\"enum\":[\"on\",\"off\"]}},\"required\":[\"light\",\"action\"]}",
            Tool.Sensitivity.LOW, Tool.Mode.SILENT,
            null, null, lightControl));

        registry.register(new ToolDefinition(
            "mirror_control",
            "???????????????",
            "{\"type\":\"object\",\"properties\":{\"side\":{\"type\":\"string\",\"enum\":[\"left\",\"right\",\"both\"]},\"action\":{\"type\":\"string\",\"enum\":[\"fold\",\"unfold\",\"heat_on\",\"heat_off\"]}},\"required\":[\"side\",\"action\"]}",
            Tool.Sensitivity.LOW, Tool.Mode.SILENT,
            null, null, mirrorControl));

        return registry;
    }
}

