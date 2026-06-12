package com.example.carchat.ui.floatpanel;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

public class VehicleControlDisplayStateTest {

    @Test
    public void applyingOneFieldKeepsOtherValuesAtPreviousState() {
        VehicleControlDisplayState previous = VehicleControlDisplayState.fromValues(values(
            "battery", 78,
            "range", 320,
            "acOn", false,
            "acTemperature", 24
        ));
        VehicleControlDisplayState latest = VehicleControlDisplayState.fromValues(values(
            "battery", 42,
            "range", 180,
            "acOn", true,
            "acTemperature", 22
        ));

        previous.applyFieldsFrom(latest, Arrays.asList("battery"));

        assertEquals(42, previous.getBattery());
        assertEquals(320, previous.getRange());
        assertFalse(previous.isAcOn());
        assertEquals(24, previous.getAcTemperature());
    }

    @Test
    public void applyingLaterFieldRevealsNextValueWithoutChangingAlreadyStableValues() {
        VehicleControlDisplayState display = VehicleControlDisplayState.fromValues(values(
            "battery", 78,
            "acOn", false,
            "acTemperature", 24
        ));
        VehicleControlDisplayState latest = VehicleControlDisplayState.fromValues(values(
            "battery", 42,
            "acOn", true,
            "acTemperature", 22
        ));

        display.applyFieldsFrom(latest, Arrays.asList("battery"));
        display.applyFieldsFrom(latest, Arrays.asList("acOn"));

        assertEquals(42, display.getBattery());
        assertTrue(display.isAcOn());
        assertEquals(24, display.getAcTemperature());
    }

    private static Map<String, Object> values(Object... pairs) {
        Map<String, Object> values = new HashMap<>();
        for (int i = 0; i < pairs.length; i += 2) {
            values.put((String) pairs[i], pairs[i + 1]);
        }
        return values;
    }
}
