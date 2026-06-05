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
import com.example.carchat.domain.usecase.executors.PlayMusicExecutor;
import com.example.carchat.domain.usecase.executors.NavigationExecutor;
import com.example.carchat.domain.usecase.executors.QueryLocationExecutor;
import com.example.carchat.domain.usecase.executors.SetDriveModeExecutor;
import com.example.carchat.domain.usecase.executors.CeilingScreenControlExecutor;
import com.example.carchat.domain.usecase.executors.AmbientLightControlExecutor;
import com.example.carchat.domain.usecase.executors.SoundEffectExecutor;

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
            MirrorControlExecutor mirrorControl,
            PlayMusicExecutor playMusicExecutor,
            NavigationExecutor navigationExecutor,
            QueryLocationExecutor queryLocation,
            SetDriveModeExecutor setDriveMode,
            SoundEffectExecutor soundEffect,
            CeilingScreenControlExecutor ceilingScreen,
            AmbientLightControlExecutor ambientLight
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
            "vehicle_ac_control",
            "控制车辆空调，包括开关、温度、模式、风量档位",
            "{\"type\":\"object\",\"properties\":{\"on\":{\"type\":\"boolean\"},\"temperature\":{\"type\":\"integer\",\"minimum\":16,\"maximum\":30},\"mode\":{\"type\":\"string\",\"enum\":[\"cooling\",\"heating\",\"ventilation\",\"auto\"]},\"fan_speed\":{\"type\":\"integer\",\"minimum\":1,\"maximum\":7},\"airflow\":{\"type\":\"string\",\"enum\":[\"face\",\"feet\",\"face_feet\",\"defrost\",\"avoid_people\"]}}}",
            Tool.Sensitivity.LOW, Tool.Mode.SILENT,
            null, null, vehicleAcControl));

        registry.register(new ToolDefinition(
            "query_battery_status",
            "查询电池电量百分比",
            "{\"type\":\"object\",\"properties\":{}}",
            Tool.Sensitivity.LOW, Tool.Mode.SILENT,
            null, null, queryBattery));

        registry.register(new ToolDefinition(
            "query_range_status",
            "查询剩余续航里程",
            "{\"type\":\"object\",\"properties\":{}}",
            Tool.Sensitivity.LOW, Tool.Mode.SILENT,
            null, null, queryRange));

        registry.register(new ToolDefinition(
            "query_tire_status",
            "查询胎压是否正常",
            "{\"type\":\"object\",\"properties\":{}}",
            Tool.Sensitivity.LOW, Tool.Mode.SILENT,
            null, null, queryTire));

        registry.register(new ToolDefinition(
            "query_door_status",
            "查询车门锁定状态",
            "{\"type\":\"object\",\"properties\":{}}",
            Tool.Sensitivity.LOW, Tool.Mode.SILENT,
            null, null, queryDoor));

        registry.register(new ToolDefinition(
            "query_window_status",
            "查询车窗开关状态",
            "{\"type\":\"object\",\"properties\":{}}",
            Tool.Sensitivity.LOW, Tool.Mode.SILENT,
            null, null, queryWindow));

        registry.register(new ToolDefinition(
            "query_seat_status",
            "查询座椅位置和加热状态",
            "{\"type\":\"object\",\"properties\":{}}",
            Tool.Sensitivity.LOW, Tool.Mode.SILENT,
            null, null, querySeat));

        registry.register(new ToolDefinition(
            "query_wiper_status",
            "查询雨刷工作状态",
            "{\"type\":\"object\",\"properties\":{}}",
            Tool.Sensitivity.LOW, Tool.Mode.SILENT,
            null, null, queryWiper));

        registry.register(new ToolDefinition(
            "query_light_status",
            "查询灯光开关状态",
            "{\"type\":\"object\",\"properties\":{}}",
            Tool.Sensitivity.LOW, Tool.Mode.SILENT,
            null, null, queryLight));

        registry.register(new ToolDefinition(
            "query_mirror_status",
            "查询后视镜折叠和加热状态",
            "{\"type\":\"object\",\"properties\":{}}",
            Tool.Sensitivity.LOW, Tool.Mode.SILENT,
            null, null, queryMirror));

        registry.register(new ToolDefinition(
            "door_control",
            "控制车门上锁/解锁",
            "{\"type\":\"object\",\"properties\":{\"position\":{\"type\":\"string\",\"enum\":[\"driver\",\"passenger\",\"rear_left\",\"rear_right\",\"all\"]},\"action\":{\"type\":\"string\",\"enum\":[\"lock\",\"unlock\"]}},\"required\":[\"position\",\"action\"]}",
            Tool.Sensitivity.LOW, Tool.Mode.SILENT,
            null, null, doorControl));

        registry.register(new ToolDefinition(
            "window_control",
            "控制车窗开关及开度",
            "{\"type\":\"object\",\"properties\":{\"position\":{\"type\":\"string\",\"enum\":[\"front_left\",\"front_right\",\"rear_left\",\"rear_right\",\"all\"]},\"action\":{\"type\":\"string\",\"enum\":[\"open\",\"close\"]},\"percentage\":{\"type\":\"integer\",\"minimum\":0,\"maximum\":100}},\"required\":[\"position\",\"action\"]}",
            Tool.Sensitivity.LOW, Tool.Mode.SILENT,
            null, null, windowControl));

        registry.register(new ToolDefinition(
            "seat_control",
            "控制座椅加热/制冷/位置",
            "{\"type\":\"object\",\"properties\":{\"position\":{\"type\":\"string\",\"enum\":[\"driver\",\"passenger\",\"rear_left\",\"rear_right\",\"rear_all\"]},\"action\":{\"type\":\"string\",\"enum\":[\"heating\",\"cooling\",\"move_forward\",\"move_back\",\"flatten\",\"restore\",\"fold\",\"unfold\"]},\"value\":{\"type\":\"integer\",\"minimum\":0,\"maximum\":3}},\"required\":[\"position\",\"action\"]}",
            Tool.Sensitivity.LOW, Tool.Mode.SILENT,
            null, null, seatControl));

        registry.register(new ToolDefinition(
            "wiper_control",
            "控制雨刷工作模式",
            "{\"type\":\"object\",\"properties\":{\"position\":{\"type\":\"string\",\"enum\":[\"front\",\"rear\"]},\"action\":{\"type\":\"string\",\"enum\":[\"off\",\"low\",\"high\",\"auto\"]}},\"required\":[\"position\",\"action\"]}",
            Tool.Sensitivity.LOW, Tool.Mode.SILENT,
            null, null, wiperControl));

        registry.register(new ToolDefinition(
            "light_control",
            "控制灯光开关",
            "{\"type\":\"object\",\"properties\":{\"light\":{\"type\":\"string\",\"enum\":[\"low_beam\",\"high_beam\",\"fog\",\"position_lamp\",\"interior\",\"hazard\"]},\"action\":{\"type\":\"string\",\"enum\":[\"on\",\"off\"]}},\"required\":[\"light\",\"action\"]}",
            Tool.Sensitivity.LOW, Tool.Mode.SILENT,
            null, null, lightControl));

        registry.register(new ToolDefinition(
            "mirror_control",
            "控制后视镜折叠和加热",
            "{\"type\":\"object\",\"properties\":{\"side\":{\"type\":\"string\",\"enum\":[\"left\",\"right\",\"both\"]},\"action\":{\"type\":\"string\",\"enum\":[\"fold\",\"unfold\",\"heat_on\",\"heat_off\"]}},\"required\":[\"side\",\"action\"]}",
            Tool.Sensitivity.LOW, Tool.Mode.SILENT,
            null, null, mirrorControl));

        registry.register(new ToolDefinition(
            "play_music",
            "播放音乐，支持播放和停止",
            "{\"type\":\"object\",\"properties\":{\"action\":{\"type\":\"string\",\"description\":\"play 或 stop\"},\"song_name\":{\"type\":\"string\",\"description\":\"歌曲名\"},\"artist\":{\"type\":\"string\",\"description\":\"歌手名\"}},\"required\":[\"action\"]}",
            Tool.Sensitivity.LOW, Tool.Mode.SILENT,
            null, null, playMusicExecutor));

        registry.register(new ToolDefinition(
            "navigation",
            "导航功能，支持开始和停止导航。调用时请根据地理知识提供目的地的经纬度坐标(lat/lon)，坐标精度到小数点后4位",
            "{\"type\":\"object\",\"properties\":{\"action\":{\"type\":\"string\",\"description\":\"start 或 stop\"},\"destination\":{\"type\":\"string\",\"description\":\"目的地名称\"},\"distance\":{\"type\":\"string\",\"description\":\"距离\"},\"eta\":{\"type\":\"string\",\"description\":\"预计时长\"},\"lat\":{\"type\":\"number\",\"description\":\"目的地纬度\"},\"lon\":{\"type\":\"number\",\"description\":\"目的地经度\"}},\"required\":[\"action\"]}",
            Tool.Sensitivity.LOW, Tool.Mode.SILENT,
            null, null, navigationExecutor));

        registry.register(new ToolDefinition(
            "query_location",
            "获取当前GPS位置并搜索附近地点",
            "{\"type\":\"object\",\"properties\":{\"search_keyword\":{\"type\":\"string\",\"description\":\"搜索关键词，例如充电站、医院、加油站，默认充电站\"}}}",
            Tool.Sensitivity.LOW, Tool.Mode.SILENT,
            null, null, queryLocation));

        registry.register(new ToolDefinition(
            "set_drive_mode",
            "切换驾驶模式: eco(节能)/normal(标准)",
            "{\"type\":\"object\",\"properties\":{\"mode\":{\"type\":\"string\",\"description\":\"eco 或 normal\"}},\"required\":[\"mode\"]}",
            Tool.Sensitivity.LOW, Tool.Mode.SILENT,
            null, null, setDriveMode));

        registry.register(new ToolDefinition(
            "ceiling_screen_control",
            "控制吸顶屏开关",
            "{\"type\":\"object\",\"properties\":{\"action\":{\"type\":\"string\",\"enum\":[\"on\",\"off\"]}},\"required\":[\"action\"]}",
            Tool.Sensitivity.LOW, Tool.Mode.SILENT,
            null, null, ceilingScreen));

        registry.register(new ToolDefinition(
            "ambient_light_control",
            "控制氛围灯颜色和模式",
            "{\"type\":\"object\",\"properties\":{\"color\":{\"type\":\"string\",\"enum\":[\"off\",\"red\",\"blue\",\"green\",\"purple\",\"yellow\",\"white\"]},\"mode\":{\"type\":\"string\",\"enum\":[\"static\",\"breathing\",\"gradient\"]}}}",
            Tool.Sensitivity.LOW, Tool.Mode.SILENT,
            null, null, ambientLight));

        registry.register(new ToolDefinition(
            "sound_effect_control",
            "控制车内自然音效（白噪音、雨声等）",
            "{\"type\":\"object\",\"properties\":{\"effect\":{\"type\":\"string\",\"enum\":[\"off\",\"white_noise\",\"rain\",\"ocean\",\"stream\",\"birdsong\"]}},\"required\":[\"effect\"]}",
            Tool.Sensitivity.LOW, Tool.Mode.SILENT,
            null, null, soundEffect));

        return registry;
    }
}
