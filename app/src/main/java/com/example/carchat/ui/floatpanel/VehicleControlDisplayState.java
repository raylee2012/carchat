package com.example.carchat.ui.floatpanel;

import com.example.carchat.domain.model.VehicleState;

import java.util.Collection;
import java.util.Map;

public class VehicleControlDisplayState {
    private int battery;
    private int range;
    private String tirePressure;
    private boolean ecoMode;
    private boolean acOn;
    private int acTemperature;
    private String acMode;
    private int acFanSpeed;
    private String acAirflow;
    private int driverSeatHeating;
    private int passengerSeatHeating;
    private boolean ceilingScreenOn;
    private String soundEffect;
    private String ambientColor;
    private String ambientMode;

    public static VehicleControlDisplayState fromVehicleState(VehicleState state) {
        VehicleControlDisplayState display = new VehicleControlDisplayState();
        display.battery = state.getBattery();
        display.range = state.getRange();
        display.tirePressure = state.getTirePressure();
        display.ecoMode = state.isEcoMode();
        display.acOn = state.isAcOn();
        display.acTemperature = state.getAcTemperature();
        display.acMode = state.getAcMode();
        display.acFanSpeed = state.getAcFanSpeed();
        display.acAirflow = state.getAcAirflow();
        display.driverSeatHeating = parseSeatHeating(state.getSeatStatus(), "主驾座椅");
        display.passengerSeatHeating = parseSeatHeating(state.getSeatStatus(), "副驾座椅");
        display.ceilingScreenOn = state.isCeilingScreenOn();
        display.soundEffect = state.getSoundEffect();
        display.ambientColor = state.getAmbientColor();
        display.ambientMode = state.getAmbientMode();
        return display;
    }

    public static VehicleControlDisplayState fromValues(Map<String, Object> values) {
        VehicleControlDisplayState display = new VehicleControlDisplayState();
        display.battery = getInt(values, "battery", 0);
        display.range = getInt(values, "range", 0);
        display.tirePressure = getString(values, "tirePressure", "");
        display.ecoMode = getBoolean(values, "ecoMode", false);
        display.acOn = getBoolean(values, "acOn", false);
        display.acTemperature = getInt(values, "acTemperature", 24);
        display.acMode = getString(values, "acMode", "auto");
        display.acFanSpeed = getInt(values, "acFanSpeed", 3);
        display.acAirflow = getString(values, "acAirflow", "face");
        display.driverSeatHeating = getInt(values, "seatHeating_driver", 0);
        display.passengerSeatHeating = getInt(values, "seatHeating_passenger", 0);
        display.ceilingScreenOn = getBoolean(values, "ceilingScreenOn", false);
        display.soundEffect = getString(values, "soundEffect", "off");
        display.ambientColor = getString(values, "ambientColor", "off");
        display.ambientMode = getString(values, "ambientMode", "static");
        return display;
    }

    public VehicleControlDisplayState copy() {
        VehicleControlDisplayState copy = new VehicleControlDisplayState();
        copy.battery = battery;
        copy.range = range;
        copy.tirePressure = tirePressure;
        copy.ecoMode = ecoMode;
        copy.acOn = acOn;
        copy.acTemperature = acTemperature;
        copy.acMode = acMode;
        copy.acFanSpeed = acFanSpeed;
        copy.acAirflow = acAirflow;
        copy.driverSeatHeating = driverSeatHeating;
        copy.passengerSeatHeating = passengerSeatHeating;
        copy.ceilingScreenOn = ceilingScreenOn;
        copy.soundEffect = soundEffect;
        copy.ambientColor = ambientColor;
        copy.ambientMode = ambientMode;
        return copy;
    }

    public void applyFieldsFrom(VehicleControlDisplayState latest, Collection<String> fields) {
        if (latest == null || fields == null) return;
        for (String field : fields) {
            applyFieldFrom(latest, field);
        }
    }

    private void applyFieldFrom(VehicleControlDisplayState latest, String field) {
        if ("battery".equals(field)) battery = latest.battery;
        else if ("range".equals(field)) range = latest.range;
        else if ("tirePressure".equals(field)) tirePressure = latest.tirePressure;
        else if ("ecoMode".equals(field)) ecoMode = latest.ecoMode;
        else if ("acOn".equals(field)) acOn = latest.acOn;
        else if ("acTemperature".equals(field)) acTemperature = latest.acTemperature;
        else if ("acMode".equals(field)) acMode = latest.acMode;
        else if ("acFanSpeed".equals(field)) acFanSpeed = latest.acFanSpeed;
        else if ("acAirflow".equals(field)) acAirflow = latest.acAirflow;
        else if ("seatHeating_driver".equals(field)) driverSeatHeating = latest.driverSeatHeating;
        else if ("seatHeating_passenger".equals(field)) passengerSeatHeating = latest.passengerSeatHeating;
        else if ("ceilingScreenOn".equals(field)) ceilingScreenOn = latest.ceilingScreenOn;
        else if ("soundEffect".equals(field)) soundEffect = latest.soundEffect;
        else if ("ambientColor".equals(field)) ambientColor = latest.ambientColor;
        else if ("ambientMode".equals(field)) ambientMode = latest.ambientMode;
    }

    public int getBattery() { return battery; }
    public int getRange() { return range; }
    public String getTirePressure() { return tirePressure; }
    public boolean isEcoMode() { return ecoMode; }
    public boolean isAcOn() { return acOn; }
    public int getAcTemperature() { return acTemperature; }
    public String getAcMode() { return acMode; }
    public int getAcFanSpeed() { return acFanSpeed; }
    public String getAcAirflow() { return acAirflow; }
    public int getDriverSeatHeating() { return driverSeatHeating; }
    public int getPassengerSeatHeating() { return passengerSeatHeating; }
    public boolean isCeilingScreenOn() { return ceilingScreenOn; }
    public String getSoundEffect() { return soundEffect; }
    public String getAmbientColor() { return ambientColor; }
    public String getAmbientMode() { return ambientMode; }

    private static int getInt(Map<String, Object> values, String key, int fallback) {
        Object value = values.get(key);
        return value instanceof Number ? ((Number) value).intValue() : fallback;
    }

    private static boolean getBoolean(Map<String, Object> values, String key, boolean fallback) {
        Object value = values.get(key);
        return value instanceof Boolean ? (Boolean) value : fallback;
    }

    private static String getString(Map<String, Object> values, String key, String fallback) {
        Object value = values.get(key);
        return value instanceof String ? (String) value : fallback;
    }

    private static int parseSeatHeating(String status, String marker) {
        if (status == null) return 0;
        int idx = status.indexOf(marker);
        if (idx < 0) return 0;
        int heatIdx = status.indexOf("加热:", idx);
        if (heatIdx < 0) return 0;
        String sub = status.substring(heatIdx + 3).trim();
        if (sub.startsWith("关闭") || sub.startsWith("0")) return 0;
        try {
            return Integer.parseInt(sub.substring(0, 1));
        } catch (RuntimeException e) {
            return 0;
        }
    }
}
