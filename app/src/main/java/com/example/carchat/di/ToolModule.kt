package com.example.carchat.di

import com.example.carchat.data.local.ToolRegistry
import com.example.carchat.domain.model.Tool
import com.example.carchat.domain.usecase.ToolDefinition
import com.example.carchat.domain.usecase.executors.AmbientLightControlExecutor
import com.example.carchat.domain.usecase.executors.CeilingScreenControlExecutor
import com.example.carchat.domain.usecase.executors.NavigationExecutor
import com.example.carchat.domain.usecase.executors.PlayMusicExecutor
import com.example.carchat.domain.usecase.executors.QueryAcStatusExecutor
import com.example.carchat.domain.usecase.executors.QueryBatteryStatusExecutor
import com.example.carchat.domain.usecase.executors.QueryDoorStatusExecutor
import com.example.carchat.domain.usecase.executors.QueryLightStatusExecutor
import com.example.carchat.domain.usecase.executors.QueryLocationExecutor
import com.example.carchat.domain.usecase.executors.QueryMirrorStatusExecutor
import com.example.carchat.domain.usecase.executors.QueryRangeStatusExecutor
import com.example.carchat.domain.usecase.executors.QuerySeatStatusExecutor
import com.example.carchat.domain.usecase.executors.QueryTireStatusExecutor
import com.example.carchat.domain.usecase.executors.QueryWindowStatusExecutor
import com.example.carchat.domain.usecase.executors.QueryWiperStatusExecutor
import com.example.carchat.domain.usecase.executors.SeatControlExecutor
import com.example.carchat.domain.usecase.executors.SetDriveModeExecutor
import com.example.carchat.domain.usecase.executors.SoundEffectExecutor
import com.example.carchat.domain.usecase.executors.VehicleAcControlExecutor
import com.example.carchat.domain.usecase.executors.VideoSearchExecutor
import dagger.Module
import dagger.Provides
import dagger.hilt.InstallIn
import dagger.hilt.components.SingletonComponent
import javax.inject.Singleton

@Module
@InstallIn(SingletonComponent::class)
object ToolModule {

    @Provides
    @Singleton
    fun provideToolRegistry(
        queryAcStatus: QueryAcStatusExecutor,
        queryBattery: QueryBatteryStatusExecutor,
        queryRange: QueryRangeStatusExecutor,
        queryTire: QueryTireStatusExecutor,
        queryDoor: QueryDoorStatusExecutor,
        queryWindow: QueryWindowStatusExecutor,
        querySeat: QuerySeatStatusExecutor,
        queryWiper: QueryWiperStatusExecutor,
        queryLight: QueryLightStatusExecutor,
        queryMirror: QueryMirrorStatusExecutor,
        vehicleAcControl: VehicleAcControlExecutor,
        seatControl: SeatControlExecutor,
        playMusicExecutor: PlayMusicExecutor,
        navigationExecutor: NavigationExecutor,
        queryLocation: QueryLocationExecutor,
        setDriveMode: SetDriveModeExecutor,
        soundEffect: SoundEffectExecutor,
        ceilingScreen: CeilingScreenControlExecutor,
        ambientLight: AmbientLightControlExecutor,
        videoSearch: VideoSearchExecutor,
    ): ToolRegistry = ToolRegistry().apply {
        register(
            ToolDefinition(
                "query_ac_status",
                "查询车辆空调当前状态，包括开关、温度、模式、风量",
                """{"type":"object","properties":{}}""",
                Tool.Sensitivity.LOW,
                Tool.Mode.SILENT,
                "空调: {on}, 温度{temperature}°C, 模式{mode}, 风量{fan_speed}",
                null,
                queryAcStatus,
            ),
        )

        register(
            ToolDefinition(
                "vehicle_ac_control",
                "控制车辆空调，包括开关、温度、模式、风量档位",
                """{"type":"object","properties":{"on":{"type":"boolean"},"temperature":{"type":"integer","minimum":16,"maximum":30},"mode":{"type":"string","enum":["cooling","heating","ventilation","auto"]},"fan_speed":{"type":"integer","minimum":1,"maximum":7},"airflow":{"type":"string","enum":["face","feet","face_feet","defrost","avoid_people"]}}}""",
                Tool.Sensitivity.LOW,
                Tool.Mode.SILENT,
                null,
                null,
                vehicleAcControl,
            ),
        )

        register(
            ToolDefinition(
                "query_battery_status",
                "查询电池电量百分比",
                """{"type":"object","properties":{}}""",
                Tool.Sensitivity.LOW,
                Tool.Mode.SILENT,
                null,
                null,
                queryBattery,
            ),
        )

        register(
            ToolDefinition(
                "query_range_status",
                "查询剩余续航里程",
                """{"type":"object","properties":{}}""",
                Tool.Sensitivity.LOW,
                Tool.Mode.SILENT,
                null,
                null,
                queryRange,
            ),
        )

        register(
            ToolDefinition(
                "query_tire_status",
                "查询胎压是否正常",
                """{"type":"object","properties":{}}""",
                Tool.Sensitivity.LOW,
                Tool.Mode.SILENT,
                null,
                null,
                queryTire,
            ),
        )

        register(
            ToolDefinition(
                "query_door_status",
                "查询车门锁定状态",
                """{"type":"object","properties":{}}""",
                Tool.Sensitivity.LOW,
                Tool.Mode.SILENT,
                null,
                null,
                queryDoor,
            ),
        )

        register(
            ToolDefinition(
                "query_window_status",
                "查询车窗开关状态",
                """{"type":"object","properties":{}}""",
                Tool.Sensitivity.LOW,
                Tool.Mode.SILENT,
                null,
                null,
                queryWindow,
            ),
        )

        register(
            ToolDefinition(
                "query_seat_status",
                "查询座椅位置和加热状态",
                """{"type":"object","properties":{}}""",
                Tool.Sensitivity.LOW,
                Tool.Mode.SILENT,
                null,
                null,
                querySeat,
            ),
        )

        register(
            ToolDefinition(
                "query_wiper_status",
                "查询雨刷工作状态",
                """{"type":"object","properties":{}}""",
                Tool.Sensitivity.LOW,
                Tool.Mode.SILENT,
                null,
                null,
                queryWiper,
            ),
        )

        register(
            ToolDefinition(
                "query_light_status",
                "查询灯光开关状态",
                """{"type":"object","properties":{}}""",
                Tool.Sensitivity.LOW,
                Tool.Mode.SILENT,
                null,
                null,
                queryLight,
            ),
        )

        register(
            ToolDefinition(
                "query_mirror_status",
                "查询后视镜折叠和加热状态",
                """{"type":"object","properties":{}}""",
                Tool.Sensitivity.LOW,
                Tool.Mode.SILENT,
                null,
                null,
                queryMirror,
            ),
        )

        register(
            ToolDefinition(
                "seat_control",
                "控制座椅加热/制冷/折叠/按摩",
                """{"type":"object","properties":{"position":{"type":"string","enum":["driver","passenger","rear_left","rear_right","rear_all"]},"action":{"type":"string","enum":["heating","cooling","fold","unfold","massage"]},"value":{"type":"integer","minimum":0,"maximum":3}},"required":["position","action"]}""",
                Tool.Sensitivity.LOW,
                Tool.Mode.SILENT,
                null,
                null,
                seatControl,
            ),
        )

        register(
            ToolDefinition(
                "play_music",
                "播放音乐，支持播放和停止",
                """{"type":"object","properties":{"action":{"type":"string","description":"play 或 stop"},"song_name":{"type":"string","description":"歌曲名"},"artist":{"type":"string","description":"歌手名"}},"required":["action"]}""",
                Tool.Sensitivity.LOW,
                Tool.Mode.SILENT,
                null,
                null,
                playMusicExecutor,
            ),
        )

        register(
            ToolDefinition(
                "navigation",
                "导航功能，支持开始和停止导航。调用时请根据地理知识提供目的地的经纬度坐标(lat/lon)，坐标精度到小数点后4位",
                """{"type":"object","properties":{"action":{"type":"string","description":"start 或 stop"},"destination":{"type":"string","description":"目的地名称"},"distance":{"type":"string","description":"距离"},"eta":{"type":"string","description":"预计时长"},"lat":{"type":"number","description":"目的地纬度"},"lon":{"type":"number","description":"目的地经度"}},"required":["action"]}""",
                Tool.Sensitivity.LOW,
                Tool.Mode.SILENT,
                null,
                null,
                navigationExecutor,
            ),
        )

        register(
            ToolDefinition(
                "query_location",
                "获取当前GPS位置并搜索附近地点",
                """{"type":"object","properties":{"search_keyword":{"type":"string","description":"搜索关键词，例如充电站、医院、加油站，默认充电站"}}}""",
                Tool.Sensitivity.LOW,
                Tool.Mode.SILENT,
                null,
                null,
                queryLocation,
            ),
        )

        register(
            ToolDefinition(
                "set_drive_mode",
                "切换驾驶模式: eco(节能)/normal(标准)",
                """{"type":"object","properties":{"mode":{"type":"string","description":"eco 或 normal"}},"required":["mode"]}""",
                Tool.Sensitivity.LOW,
                Tool.Mode.SILENT,
                null,
                null,
                setDriveMode,
            ),
        )

        register(
            ToolDefinition(
                "ceiling_screen_control",
                "控制吸顶屏开关",
                """{"type":"object","properties":{"action":{"type":"string","enum":["on","off"]}},"required":["action"]}""",
                Tool.Sensitivity.LOW,
                Tool.Mode.SILENT,
                null,
                null,
                ceilingScreen,
            ),
        )

        register(
            ToolDefinition(
                "ambient_light_control",
                "控制氛围灯颜色和模式",
                """{"type":"object","properties":{"color":{"type":"string","enum":["off","red","blue","green","purple","yellow","white"]},"mode":{"type":"string","enum":["static","breathing","gradient"]}}}""",
                Tool.Sensitivity.LOW,
                Tool.Mode.SILENT,
                null,
                null,
                ambientLight,
            ),
        )

        register(
            ToolDefinition(
                "sound_effect_control",
                "控制车内自然音效（白噪音、雨声等）",
                """{"type":"object","properties":{"effect":{"type":"string","enum":["off","white_noise","rain","ocean","stream","birdsong"]}},"required":["effect"]}""",
                Tool.Sensitivity.LOW,
                Tool.Mode.SILENT,
                null,
                null,
                soundEffect,
            ),
        )

        register(
            ToolDefinition(
                "video_search",
                "当用户需要车辆故障排查、操作教程、维修技巧等视频内容时调用。混合指令中也可以和导航、座椅、空调等工具一起调用。",
                """{"type":"object","properties":{"keyword":{"type":"string","description":"视频搜索关键词，必须保留汽车/车载语境，例如：汽车空调不制热排查"}},"required":["keyword"]}""",
                Tool.Sensitivity.LOW,
                Tool.Mode.SILENT,
                null,
                null,
                videoSearch,
            ),
        )
    }
}
