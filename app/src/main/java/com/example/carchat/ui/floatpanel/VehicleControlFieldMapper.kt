package com.example.carchat.ui.floatpanel

object VehicleControlFieldMapper {
    private val VISIBLE_FIELDS = linkedSetOf(
        "battery",
        "range",
        "tirePressure",
        "ecoMode",
        "acOn",
        "acTemperature",
        "acMode",
        "acFanSpeed",
        "acAirflow",
        "seatHeating_driver",
        "seatHeating_passenger",
        "ceilingScreenOn",
        "soundEffect",
        "ambientColor",
        "ambientMode",
    )

    @JvmStatic
    fun filterVisibleFields(fields: Collection<String>?): List<String> {
        if (fields == null) {
            return ArrayList()
        }
        val result = LinkedHashSet<String>()
        for (field in fields) {
            if (VISIBLE_FIELDS.contains(field)) {
                result.add(field)
            }
        }
        return ArrayList(result)
    }
}
