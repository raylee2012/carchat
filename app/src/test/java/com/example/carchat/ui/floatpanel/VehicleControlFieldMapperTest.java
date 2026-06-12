package com.example.carchat.ui.floatpanel;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.Arrays;
import java.util.List;

public class VehicleControlFieldMapperTest {

    @Test
    public void filterVisibleFields_keepsMappedFieldsAndRemovesDuplicates() {
        List<String> result = VehicleControlFieldMapper.filterVisibleFields(Arrays.asList(
            "battery",
            "destination",
            "acOn",
            "battery",
            "ambientColor",
            "unknown"
        ));

        assertEquals(Arrays.asList("battery", "acOn", "ambientColor"), result);
    }

    @Test
    public void filterVisibleFields_returnsEmptyForUnmappedFields() {
        List<String> result = VehicleControlFieldMapper.filterVisibleFields(Arrays.asList(
            "destination",
            "navigation",
            "music",
            "seatPosition_driver",
            "seatPosition_passenger"
        ));

        assertTrue(result.isEmpty());
    }

    @Test
    public void filterVisibleFields_keepsAllCurrentlyVisibleVehicleControlFields() {
        List<String> fields = Arrays.asList(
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
            "ambientMode"
        );

        assertEquals(fields, VehicleControlFieldMapper.filterVisibleFields(fields));
    }
}
