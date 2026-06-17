package com.example.carchat.domain.model

import android.os.Handler
import android.os.Looper
import javax.inject.Inject
import javax.inject.Singleton

@Singleton
open class VehicleState @Inject constructor() {

    fun interface OnStateChangeListener {
        fun onStateChanged()
    }

    private val stateChangeListeners = mutableListOf<OnStateChangeListener>()
    private val mainHandler = Handler(Looper.getMainLooper())
    private val lastChangedFields = mutableListOf<String>()

    private var battery = 78
    private var range = 320
    private var tirePressure = "正常"
    private var ecoMode = false

    private var driverDoorLocked = true
    private var passengerDoorLocked = true
    private var rearLeftDoorLocked = true
    private var rearRightDoorLocked = true

    private var frontLeftWindowOpen = false
    private var frontLeftWindowPercent = 0
    private var frontRightWindowOpen = false
    private var frontRightWindowPercent = 0
    private var rearLeftWindowOpen = false
    private var rearLeftWindowPercent = 0
    private var rearRightWindowOpen = false
    private var rearRightWindowPercent = 0

    private var driverSeatPosition = "标准"
    private var driverSeatHeating = 0
    private var passengerSeatPosition = "标准"
    private var passengerSeatHeating = 0
    private var rearLeftSeatState = "标准"
    private var rearRightSeatState = "标准"

    private var frontWiper = "关闭"
    private var rearWiper = "关闭"

    private var lowBeamOn = false
    private var highBeamOn = false
    private var fogLightOn = false
    private var positionLampOn = false
    private var interiorLightOn = false
    private var hazardLightOn = false

    private var ceilingScreenOn = false
    private var ambientColor = "off"
    private var ambientMode = "static"
    private var soundEffect = "off"

    private var leftMirrorFolded = false
    private var rightMirrorFolded = false
    private var leftMirrorHeating = false
    private var rightMirrorHeating = false

    private var acOn = false
    private var acTemperature = 24
    private var acMode = "auto"
    private var acFanSpeed = 3
    private var acAirflow = "face"

    private var songName: String? = null
    private var artist: String? = null
    private var playing = false

    private var destination: String? = null
    private var distance: String? = null
    private var eta: String? = null
    private var latitude = 0.0
    private var longitude = 0.0
    private var hasCoordinates = false
    private var navigationChangeVersion = 0

    open fun addOnStateChangeListener(listener: OnStateChangeListener?) {
        if (listener != null && !stateChangeListeners.contains(listener)) {
            stateChangeListeners.add(listener)
        }
    }

    open fun removeOnStateChangeListener(listener: OnStateChangeListener?) {
        stateChangeListeners.remove(listener)
    }

    open fun setOnStateChangeListener(listener: OnStateChangeListener?) {
        stateChangeListeners.clear()
        if (listener != null) {
            stateChangeListeners.add(listener)
        }
    }

    private fun notifyStateChanged() {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            stateChangeListeners.forEach { it.onStateChanged() }
        } else {
            mainHandler.post { stateChangeListeners.forEach { it.onStateChanged() } }
        }
    }

    open fun getLastChangedFields(): List<String> = ArrayList(lastChangedFields)

    open fun clearLastChangedFields() {
        lastChangedFields.clear()
    }

    private fun markChanged(field: String) {
        if (!lastChangedFields.contains(field)) {
            lastChangedFields.add(field)
        }
    }

    open fun getBattery(): Int = battery
    open fun setBattery(battery: Int) {
        markChanged("battery")
        this.battery = battery
        notifyStateChanged()
    }

    open fun getRange(): Int = range
    open fun setRange(range: Int) {
        markChanged("range")
        this.range = range
        notifyStateChanged()
    }

    open fun getTirePressure(): String = tirePressure
    open fun setTirePressure(tirePressure: String) {
        markChanged("tirePressure")
        this.tirePressure = tirePressure
        notifyStateChanged()
    }

    open fun isEcoMode(): Boolean = ecoMode
    open fun setEcoMode(ecoMode: Boolean) {
        markChanged("ecoMode")
        this.ecoMode = ecoMode
        notifyStateChanged()
    }

    open fun getDoorLockStatus(): String = String.format(
        "主驾车门: %s, 副驾车门: %s, 左后车门: %s, 右后车门: %s",
        if (driverDoorLocked) "关闭已锁" else "关闭解锁",
        if (passengerDoorLocked) "关闭已锁" else "关闭解锁",
        if (rearLeftDoorLocked) "关闭已锁" else "关闭解锁",
        if (rearRightDoorLocked) "关闭已锁" else "关闭解锁",
    )

    open fun setDoorLocked(position: String, locked: Boolean) {
        when (position) {
            "driver" -> { markChanged("door_driver"); driverDoorLocked = locked }
            "passenger" -> { markChanged("door_passenger"); passengerDoorLocked = locked }
            "rear_left" -> { markChanged("door_rear_left"); rearLeftDoorLocked = locked }
            "rear_right" -> { markChanged("door_rear_right"); rearRightDoorLocked = locked }
            "all" -> {
                markChanged("door_driver")
                markChanged("door_passenger")
                markChanged("door_rear_left")
                markChanged("door_rear_right")
                driverDoorLocked = locked
                passengerDoorLocked = locked
                rearLeftDoorLocked = locked
                rearRightDoorLocked = locked
            }
        }
        notifyStateChanged()
    }

    open fun isDoorLocked(position: String): Boolean = when (position) {
        "driver" -> driverDoorLocked
        "passenger" -> passengerDoorLocked
        "rear_left" -> rearLeftDoorLocked
        "rear_right" -> rearRightDoorLocked
        else -> false
    }

    open fun getWindowStatus(): String = String.format(
        "主驾车窗: %s, 副驾车窗: %s, 左后车窗: %s, 右后车窗: %s",
        windowDesc(frontLeftWindowOpen, frontLeftWindowPercent),
        windowDesc(frontRightWindowOpen, frontRightWindowPercent),
        windowDesc(rearLeftWindowOpen, rearLeftWindowPercent),
        windowDesc(rearRightWindowOpen, rearRightWindowPercent),
    )

    open fun setWindow(position: String, open: Boolean, percentage: Int) {
        when (position) {
            "front_left" -> { markChanged("window_front_left"); frontLeftWindowOpen = open; frontLeftWindowPercent = percentage }
            "front_right" -> { markChanged("window_front_right"); frontRightWindowOpen = open; frontRightWindowPercent = percentage }
            "rear_left" -> { markChanged("window_rear_left"); rearLeftWindowOpen = open; rearLeftWindowPercent = percentage }
            "rear_right" -> { markChanged("window_rear_right"); rearRightWindowOpen = open; rearRightWindowPercent = percentage }
            "all" -> {
                markChanged("window_front_left")
                markChanged("window_front_right")
                markChanged("window_rear_left")
                markChanged("window_rear_right")
                frontLeftWindowOpen = open
                frontLeftWindowPercent = percentage
                frontRightWindowOpen = open
                frontRightWindowPercent = percentage
                rearLeftWindowOpen = open
                rearLeftWindowPercent = percentage
                rearRightWindowOpen = open
                rearRightWindowPercent = percentage
            }
        }
        notifyStateChanged()
    }

    private fun windowDesc(open: Boolean, percent: Int): String {
        if (!open) return "关闭"
        return if (percent >= 100) "全开" else "开启$percent%"
    }

    open fun getSeatStatus(): String = String.format(
        "主驾座椅: 位置%s, 加热: %s; 副驾座椅: 位置%s, 加热: %s; 左后: %s, 右后: %s",
        driverSeatPosition,
        heatDesc(driverSeatHeating),
        passengerSeatPosition,
        heatDesc(passengerSeatHeating),
        rearLeftSeatState,
        rearRightSeatState,
    )

    open fun setSeatHeating(position: String, level: Int) {
        if (position == "driver") {
            markChanged("seatHeating_driver")
            driverSeatHeating = level
        } else {
            markChanged("seatHeating_passenger")
            passengerSeatHeating = level
        }
        notifyStateChanged()
    }

    open fun setSeatPosition(position: String, pos: String) {
        when (position) {
            "driver" -> { markChanged("seatPosition_driver"); driverSeatPosition = pos }
            "passenger" -> { markChanged("seatPosition_passenger"); passengerSeatPosition = pos }
            "rear_left" -> { markChanged("rearLeftSeat"); rearLeftSeatState = pos }
            "rear_right" -> { markChanged("rearRightSeat"); rearRightSeatState = pos }
            "rear_all" -> {
                markChanged("rearLeftSeat")
                rearLeftSeatState = pos
                markChanged("rearRightSeat")
                rearRightSeatState = pos
            }
        }
        notifyStateChanged()
    }

    private fun heatDesc(level: Int): String = if (level == 0) "关闭" else "${level}档"

    open fun getWiperStatus(): String = "前雨刷: $frontWiper, 后雨刷: $rearWiper"

    open fun setWiper(position: String, mode: String) {
        if (position == "front") {
            markChanged("wiper_front")
            frontWiper = mode
        } else {
            markChanged("wiper_rear")
            rearWiper = mode
        }
        notifyStateChanged()
    }

    open fun getLightStatus(): String = String.format(
        "近光灯: %s, 远光灯: %s, 雾灯: %s, 示宽灯: %s, 车内灯: %s, 双闪: %s",
        onOff(lowBeamOn),
        onOff(highBeamOn),
        onOff(fogLightOn),
        onOff(positionLampOn),
        onOff(interiorLightOn),
        onOff(hazardLightOn),
    )

    open fun setLight(light: String, on: Boolean) {
        when (light) {
            "low_beam" -> { markChanged("light_low_beam"); lowBeamOn = on }
            "high_beam" -> { markChanged("light_high_beam"); highBeamOn = on }
            "fog" -> { markChanged("light_fog"); fogLightOn = on }
            "position_lamp" -> { markChanged("light_position_lamp"); positionLampOn = on }
            "interior" -> { markChanged("light_interior"); interiorLightOn = on }
            "hazard" -> { markChanged("light_hazard"); hazardLightOn = on }
        }
        notifyStateChanged()
    }

    open fun isLightOn(light: String): Boolean = when (light) {
        "low_beam" -> lowBeamOn
        "high_beam" -> highBeamOn
        "fog" -> fogLightOn
        "position_lamp" -> positionLampOn
        "interior" -> interiorLightOn
        "hazard" -> hazardLightOn
        else -> false
    }

    private fun onOff(on: Boolean): String = if (on) "开启" else "关闭"

    open fun getMirrorStatus(): String = String.format(
        "左后视镜: %s, %s; 右后视镜: %s, %s",
        if (leftMirrorFolded) "折叠" else "正常",
        if (leftMirrorHeating) "加热开启" else "加热关闭",
        if (rightMirrorFolded) "折叠" else "正常",
        if (rightMirrorHeating) "加热开启" else "加热关闭",
    )

    open fun setMirrorFold(side: String, folded: Boolean) {
        if (side == "left" || side == "both") {
            markChanged("mirrorFold_left")
            leftMirrorFolded = folded
        }
        if (side == "right" || side == "both") {
            markChanged("mirrorFold_right")
            rightMirrorFolded = folded
        }
        notifyStateChanged()
    }

    open fun setMirrorHeating(side: String, on: Boolean) {
        if (side == "left" || side == "both") {
            markChanged("mirrorHeating_left")
            leftMirrorHeating = on
        }
        if (side == "right" || side == "both") {
            markChanged("mirrorHeating_right")
            rightMirrorHeating = on
        }
        notifyStateChanged()
    }

    open fun isCeilingScreenOn(): Boolean = ceilingScreenOn
    open fun setCeilingScreenOn(on: Boolean) {
        markChanged("ceilingScreenOn")
        ceilingScreenOn = on
        notifyStateChanged()
    }

    open fun getAmbientColor(): String = ambientColor
    open fun setAmbientColor(c: String) {
        markChanged("ambientColor")
        ambientColor = c
        notifyStateChanged()
    }

    open fun getAmbientMode(): String = ambientMode
    open fun setAmbientMode(m: String) {
        markChanged("ambientMode")
        ambientMode = m
        notifyStateChanged()
    }

    open fun getSoundEffect(): String = soundEffect
    open fun setSoundEffect(e: String) {
        markChanged("soundEffect")
        soundEffect = e
        notifyStateChanged()
    }

    open fun isAcOn(): Boolean = acOn
    open fun setAcOn(acOn: Boolean) {
        markChanged("acOn")
        this.acOn = acOn
        notifyStateChanged()
    }

    open fun getAcTemperature(): Int = acTemperature
    open fun setAcTemperature(acTemperature: Int) {
        markChanged("acTemperature")
        this.acTemperature = acTemperature
        notifyStateChanged()
    }

    open fun getAcMode(): String = acMode
    open fun setAcMode(acMode: String) {
        markChanged("acMode")
        this.acMode = acMode
        notifyStateChanged()
    }

    open fun getAcFanSpeed(): Int = acFanSpeed
    open fun setAcFanSpeed(acFanSpeed: Int) {
        markChanged("acFanSpeed")
        this.acFanSpeed = acFanSpeed
        notifyStateChanged()
    }

    open fun getAcAirflow(): String = acAirflow
    open fun setAcAirflow(acAirflow: String) {
        markChanged("acAirflow")
        this.acAirflow = acAirflow
        notifyStateChanged()
    }

    open fun getAcText(): String {
        val modeDesc = when (acMode) {
            "cooling" -> "制冷"
            "heating" -> "制热"
            "ventilation" -> "通风"
            else -> "自动"
        }
        val airflowDesc = when (acAirflow) {
            "face" -> "吹脸"
            "feet" -> "吹脚"
            "face_feet" -> "吹脸+吹脚"
            "defrost" -> "前挡除雾"
            "avoid_people" -> "避人模式"
            else -> "吹脸"
        }
        return String.format(
            "空调 %s, %d°C, %s, 风量%d档, 风向: %s",
            if (acOn) "开启" else "关闭",
            acTemperature,
            modeDesc,
            acFanSpeed,
            airflowDesc,
        )
    }

    open fun getSongName(): String? = songName
    open fun setSongName(songName: String?) {
        markChanged("songName")
        this.songName = songName
        notifyStateChanged()
    }

    open fun getArtist(): String? = artist
    open fun setArtist(artist: String?) {
        markChanged("artist")
        this.artist = artist
        notifyStateChanged()
    }

    open fun isPlaying(): Boolean = playing
    open fun setPlaying(playing: Boolean) {
        markChanged("isPlaying")
        this.playing = playing
        notifyStateChanged()
    }

    open fun hasMusic(): Boolean = playing

    open fun getMusicText(): String {
        val song = songName?.takeIf { it.isNotEmpty() } ?: "晴天"
        val art = artist?.takeIf { it.isNotEmpty() } ?: "周杰伦"
        return "🎵 $song — $art"
    }

    open fun getDestination(): String? = destination
    open fun setDestination(destination: String?) {
        markChanged("destination")
        this.destination = destination
        markNavigationChanged()
        if (destination.isNullOrEmpty()) {
            hasCoordinates = false
        }
        notifyStateChanged()
    }

    open fun getDistance(): String? = distance
    open fun setDistance(distance: String?) {
        markChanged("distance")
        this.distance = distance
        markNavigationChanged()
        notifyStateChanged()
    }

    open fun getEta(): String? = eta
    open fun setEta(eta: String?) {
        markChanged("eta")
        this.eta = eta
        markNavigationChanged()
        notifyStateChanged()
    }

    open fun hasNavi(): Boolean = !destination.isNullOrEmpty()

    open fun getNaviText(): String {
        val dist = distance?.takeIf { it.isNotEmpty() } ?: "5.8km"
        val time = eta?.takeIf { it.isNotEmpty() } ?: "15min"
        return "🧭 $destination · $dist · $time"
    }

    open fun getLatitude(): Double = latitude
    open fun setLatitude(lat: Double) {
        latitude = lat
        hasCoordinates = true
        markNavigationChanged()
    }

    open fun getLongitude(): Double = longitude
    open fun setLongitude(lon: Double) {
        longitude = lon
        hasCoordinates = true
        markNavigationChanged()
    }

    open fun hasCoordinates(): Boolean = hasCoordinates
    open fun clearCoordinates() {
        hasCoordinates = false
        markNavigationChanged()
    }

    open fun getNavigationChangeVersion(): Int = navigationChangeVersion

    private fun markNavigationChanged() {
        navigationChangeVersion++
    }

    open fun getBatteryText(): String = "电量 $battery%"
    open fun getRangeText(): String = "续航 ${range}km"
    open fun getTireText(): String = "胎压 $tirePressure"

    open fun getDoorText(index: Int): String {
        val names = arrayOf("主驾车门", "副驾车门", "左后车门", "右后车门")
        val states = booleanArrayOf(driverDoorLocked, passengerDoorLocked, rearLeftDoorLocked, rearRightDoorLocked)
        return names[index] + " " + if (states[index]) "关闭已锁" else "关闭解锁"
    }

    open fun getWindowText(index: Int): String {
        val names = arrayOf("主驾车窗", "副驾车窗", "左后车窗", "右后车窗")
        val open = booleanArrayOf(frontLeftWindowOpen, frontRightWindowOpen, rearLeftWindowOpen, rearRightWindowOpen)
        val pct = intArrayOf(frontLeftWindowPercent, frontRightWindowPercent, rearLeftWindowPercent, rearRightWindowPercent)
        if (!open[index]) return names[index] + " 关闭"
        return names[index] + " " + if (pct[index] >= 100) "全开" else "开启${pct[index]}%"
    }

    open fun getSeatText(index: Int): String {
        if (index == 0) return "主驾座椅 $driverSeatPosition"
        return "副驾座椅 $passengerSeatPosition"
    }

    open fun getWiperText(index: Int): String {
        if (index == 0) return "前雨刷 $frontWiper"
        return "后雨刷 $rearWiper"
    }

    open fun getLightText(index: Int): String {
        val names = arrayOf("近光灯", "远光灯", "雾灯", "示宽灯", "车内灯", "双闪")
        val states = booleanArrayOf(lowBeamOn, highBeamOn, fogLightOn, positionLampOn, interiorLightOn, hazardLightOn)
        return names[index] + " " + if (states[index]) "开启" else "关闭"
    }

    open fun getMirrorText(index: Int): String {
        if (index == 0) return "左后视镜 " + if (leftMirrorFolded) "折叠" else "正常"
        return "右后视镜 " + if (rightMirrorFolded) "折叠" else "正常"
    }
}
