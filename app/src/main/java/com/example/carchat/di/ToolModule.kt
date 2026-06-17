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
    ): ToolRegistry = ToolRegistry().apply {
        register(
            ToolDefinition(
                "query_ac_status",
                "????????????????????????",
                """{"type":"object","properties":{}}""",
                Tool.Sensitivity.LOW,
                Tool.Mode.SILENT,
                "??: {on}, ??{temperature}?C, ??{mode}, ??{fan_speed}",
                null,
                queryAcStatus,
            ),
        )

        register(
            ToolDefinition(
                "vehicle_ac_control",
                "??????????????????????",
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
                "?????????",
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
                "????????",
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
                "????????",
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
                "????????",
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
                "????????",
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
                "???????????",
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
                "????????",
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
                "????????",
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
                "????????????",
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
                "??????/??/??",
                """{"type":"object","properties":{"position":{"type":"string","enum":["driver","passenger","rear_left","rear_right","rear_all"]},"action":{"type":"string","enum":["heating","cooling","fold","unfold"]},"value":{"type":"integer","minimum":0,"maximum":3}},"required":["position","action"]}""",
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
                "????????????",
                """{"type":"object","properties":{"action":{"type":"string","description":"play ? stop"},"song_name":{"type":"string","description":"???"},"artist":{"type":"string","description":"???"}},"required":["action"]}""",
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
                "????????????????????????????????????(lat/lon)??????????4?",
                """{"type":"object","properties":{"action":{"type":"string","description":"start ? stop"},"destination":{"type":"string","description":"?????"},"distance":{"type":"string","description":"??"},"eta":{"type":"string","description":"????"},"lat":{"type":"number","description":"?????"},"lon":{"type":"number","description":"?????"}},"required":["action"]}""",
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
                "????GPS?????????",
                """{"type":"object","properties":{"search_keyword":{"type":"string","description":"????????????????????????"}}}""",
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
                "??????: eco(??)/normal(??)",
                """{"type":"object","properties":{"mode":{"type":"string","description":"eco ? normal"}},"required":["mode"]}""",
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
                "???????",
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
                "??????????",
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
                "?????????????????",
                """{"type":"object","properties":{"effect":{"type":"string","enum":["off","white_noise","rain","ocean","stream","birdsong"]}},"required":["effect"]}""",
                Tool.Sensitivity.LOW,
                Tool.Mode.SILENT,
                null,
                null,
                soundEffect,
            ),
        )
    }
}
