package com.example.carchat.ui.floatpanel

import com.example.carchat.domain.model.VehicleState

class VehicleControlDisplayState {
    private var battery = 0
    private var range = 0
    private var tirePressure: String? = null
    private var ecoMode = false
    private var acOn = false
    private var acTemperature = 0
    private var acMode: String? = null
    private var acFanSpeed = 0
    private var acAirflow: String? = null
    private var driverSeatHeating = 0
    private var passengerSeatHeating = 0
    private var ceilingScreenOn = false
    private var soundEffect: String? = null
    private var ambientColor: String? = null
    private var ambientMode: String? = null

    fun copy(): VehicleControlDisplayState {
        val copy = VehicleControlDisplayState()
        copy.battery = battery
        copy.range = range
        copy.tirePressure = tirePressure
        copy.ecoMode = ecoMode
        copy.acOn = acOn
        copy.acTemperature = acTemperature
        copy.acMode = acMode
        copy.acFanSpeed = acFanSpeed
        copy.acAirflow = acAirflow
        copy.driverSeatHeating = driverSeatHeating
        copy.passengerSeatHeating = passengerSeatHeating
        copy.ceilingScreenOn = ceilingScreenOn
        copy.soundEffect = soundEffect
        copy.ambientColor = ambientColor
        copy.ambientMode = ambientMode
        return copy
    }

    fun applyFieldsFrom(latest: VehicleControlDisplayState?, fields: Collection<String>?) {
        if (latest == null || fields == null) return
        for (field in fields) {
            applyFieldFrom(latest, field)
        }
    }

    private fun applyFieldFrom(latest: VehicleControlDisplayState, field: String?) {
        when (field) {
            "battery" -> battery = latest.battery
            "range" -> range = latest.range
            "tirePressure" -> tirePressure = latest.tirePressure
            "ecoMode" -> ecoMode = latest.ecoMode
            "acOn" -> acOn = latest.acOn
            "acTemperature" -> acTemperature = latest.acTemperature
            "acMode" -> acMode = latest.acMode
            "acFanSpeed" -> acFanSpeed = latest.acFanSpeed
            "acAirflow" -> acAirflow = latest.acAirflow
            "seatHeating_driver" -> driverSeatHeating = latest.driverSeatHeating
            "seatHeating_passenger" -> passengerSeatHeating = latest.passengerSeatHeating
            "ceilingScreenOn" -> ceilingScreenOn = latest.ceilingScreenOn
            "soundEffect" -> soundEffect = latest.soundEffect
            "ambientColor" -> ambientColor = latest.ambientColor
            "ambientMode" -> ambientMode = latest.ambientMode
        }
    }

    fun getBattery(): Int = battery
    fun getRange(): Int = range
    fun getTirePressure(): String? = tirePressure
    fun isEcoMode(): Boolean = ecoMode
    fun isAcOn(): Boolean = acOn
    fun getAcTemperature(): Int = acTemperature
    fun getAcMode(): String? = acMode
    fun getAcFanSpeed(): Int = acFanSpeed
    fun getAcAirflow(): String? = acAirflow
    fun getDriverSeatHeating(): Int = driverSeatHeating
    fun getPassengerSeatHeating(): Int = passengerSeatHeating
    fun isCeilingScreenOn(): Boolean = ceilingScreenOn
    fun getSoundEffect(): String? = soundEffect
    fun getAmbientColor(): String? = ambientColor
    fun getAmbientMode(): String? = ambientMode

    companion object {
        @JvmStatic
        fun fromVehicleState(state: VehicleState): VehicleControlDisplayState {
            val display = VehicleControlDisplayState()
            display.battery = state.getBattery()
            display.range = state.getRange()
            display.tirePressure = state.getTirePressure()
            display.ecoMode = state.isEcoMode()
            display.acOn = state.isAcOn()
            display.acTemperature = state.getAcTemperature()
            display.acMode = state.getAcMode()
            display.acFanSpeed = state.getAcFanSpeed()
            display.acAirflow = state.getAcAirflow()
            display.driverSeatHeating = parseSeatHeating(state.getSeatStatus(), "主驾座椅")
            display.passengerSeatHeating = parseSeatHeating(state.getSeatStatus(), "副驾座椅")
            display.ceilingScreenOn = state.isCeilingScreenOn()
            display.soundEffect = state.getSoundEffect()
            display.ambientColor = state.getAmbientColor()
            display.ambientMode = state.getAmbientMode()
            return display
        }

        @JvmStatic
        fun fromValues(values: Map<String, Any?>): VehicleControlDisplayState {
            val display = VehicleControlDisplayState()
            display.battery = getInt(values, "battery", 0)
            display.range = getInt(values, "range", 0)
            display.tirePressure = getString(values, "tirePressure", "")
            display.ecoMode = getBoolean(values, "ecoMode", false)
            display.acOn = getBoolean(values, "acOn", false)
            display.acTemperature = getInt(values, "acTemperature", 24)
            display.acMode = getString(values, "acMode", "auto")
            display.acFanSpeed = getInt(values, "acFanSpeed", 3)
            display.acAirflow = getString(values, "acAirflow", "face")
            display.driverSeatHeating = getInt(values, "seatHeating_driver", 0)
            display.passengerSeatHeating = getInt(values, "seatHeating_passenger", 0)
            display.ceilingScreenOn = getBoolean(values, "ceilingScreenOn", false)
            display.soundEffect = getString(values, "soundEffect", "off")
            display.ambientColor = getString(values, "ambientColor", "off")
            display.ambientMode = getString(values, "ambientMode", "static")
            return display
        }

        private fun getInt(values: Map<String, Any?>, key: String, fallback: Int): Int {
            val value = values[key]
            return if (value is Number) value.toInt() else fallback
        }

        private fun getBoolean(values: Map<String, Any?>, key: String, fallback: Boolean): Boolean {
            val value = values[key]
            return if (value is Boolean) value else fallback
        }

        private fun getString(values: Map<String, Any?>, key: String, fallback: String): String {
            val value = values[key]
            return if (value is String) value else fallback
        }

        private fun parseSeatHeating(status: String?, marker: String): Int {
            if (status == null) return 0
            val idx = status.indexOf(marker)
            if (idx < 0) return 0
            val heatIdx = status.indexOf("加热:", idx)
            if (heatIdx < 0) return 0
            val sub = status.substring(heatIdx + 3).trim()
            if (sub.startsWith("关闭") || sub.startsWith("0")) return 0
            return try {
                sub.substring(0, 1).toInt()
            } catch (e: RuntimeException) {
                0
            }
        }
    }
}
