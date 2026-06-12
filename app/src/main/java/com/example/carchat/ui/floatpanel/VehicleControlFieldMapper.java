package com.example.carchat.ui.floatpanel;

import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

public final class VehicleControlFieldMapper {
    private static final Set<String> VISIBLE_FIELDS = new LinkedHashSet<>();

    static {
        VISIBLE_FIELDS.add("battery");
        VISIBLE_FIELDS.add("range");
        VISIBLE_FIELDS.add("tirePressure");
        VISIBLE_FIELDS.add("ecoMode");
        VISIBLE_FIELDS.add("acOn");
        VISIBLE_FIELDS.add("acTemperature");
        VISIBLE_FIELDS.add("acMode");
        VISIBLE_FIELDS.add("acFanSpeed");
        VISIBLE_FIELDS.add("acAirflow");
        VISIBLE_FIELDS.add("seatHeating_driver");
        VISIBLE_FIELDS.add("seatHeating_passenger");
        VISIBLE_FIELDS.add("ceilingScreenOn");
        VISIBLE_FIELDS.add("soundEffect");
        VISIBLE_FIELDS.add("ambientColor");
        VISIBLE_FIELDS.add("ambientMode");
    }

    private VehicleControlFieldMapper() {
    }

    public static List<String> filterVisibleFields(Collection<String> fields) {
        LinkedHashSet<String> result = new LinkedHashSet<>();
        if (fields == null) {
            return new ArrayList<>();
        }
        for (String field : fields) {
            if (VISIBLE_FIELDS.contains(field)) {
                result.add(field);
            }
        }
        return new ArrayList<>(result);
    }
}
