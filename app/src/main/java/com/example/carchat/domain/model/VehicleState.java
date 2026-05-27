package com.example.carchat.domain.model;

import java.util.ArrayList;
import java.util.List;

import android.os.Handler;
import android.os.Looper;

import javax.inject.Inject;
import javax.inject.Singleton;

@Singleton
public class VehicleState {

    @Inject
    public VehicleState() {}

    public interface OnStateChangeListener {
        void onStateChanged();
    }
    private final java.util.List<OnStateChangeListener> stateChangeListeners = new java.util.ArrayList<>();
    private final Handler mainHandler = new Handler(Looper.getMainLooper());

    public void addOnStateChangeListener(OnStateChangeListener listener) {
        if (listener != null && !stateChangeListeners.contains(listener)) {
            stateChangeListeners.add(listener);
        }
    }

    public void removeOnStateChangeListener(OnStateChangeListener listener) {
        stateChangeListeners.remove(listener);
    }

    public void setOnStateChangeListener(OnStateChangeListener listener) {
        stateChangeListeners.clear();
        if (listener != null) {
            stateChangeListeners.add(listener);
        }
    }
    private void notifyStateChanged() {
        if (Looper.myLooper() == Looper.getMainLooper()) {
            for (OnStateChangeListener l : stateChangeListeners) {
                l.onStateChanged();
            }
        } else {
            mainHandler.post(() -> {
                for (OnStateChangeListener l : stateChangeListeners) {
                    l.onStateChanged();
                }
            });
        }
    }

    private final List<String> lastChangedFields = new ArrayList<>();

    public List<String> getLastChangedFields() {
        return new ArrayList<>(lastChangedFields);
    }

    public void clearLastChangedFields() {
        lastChangedFields.clear();
    }

    private void markChanged(String field) {
        if (!lastChangedFields.contains(field)) {
            lastChangedFields.add(field);
        }
    }

    // ???
    private int battery = 78;
    // ???
    private int range = 320;
    // ???
    private String tirePressure = "???";

    // ???????? true=???
    private boolean driverDoorLocked = true;
    private boolean passengerDoorLocked = true;
    private boolean rearLeftDoorLocked = true;
    private boolean rearRightDoorLocked = true;

    // ??????? false=???, percentage=????    private boolean frontLeftWindowOpen = false;
    private int frontLeftWindowPercent = 0;
    private boolean frontRightWindowOpen = false;
    private int frontRightWindowPercent = 0;
    private boolean rearLeftWindowOpen = false;
    private int rearLeftWindowPercent = 0;
    private boolean rearRightWindowOpen = false;
    private int rearRightWindowPercent = 0;

    // ???: ?????? 0=???
    private String driverSeatPosition = "???";
    private int driverSeatHeating = 0;
    private String passengerSeatPosition = "???";
    private int passengerSeatHeating = 0;

    // ???
    private String frontWiper = "???";
    private String rearWiper = "???";

    // ???
    private boolean lowBeamOn = false;
    private boolean highBeamOn = false;
    private boolean fogLightOn = false;
    private boolean positionLampOn = false;
    private boolean interiorLightOn = false;
    private boolean hazardLightOn = false;

    // ?????    private boolean leftMirrorFolded = false;
    private boolean rightMirrorFolded = false;
    private boolean leftMirrorHeating = false;
    private boolean rightMirrorHeating = false;

    // ===== ???/???/??? =====

    public int getBattery() { return battery; }
    public void setBattery(int battery) { markChanged("battery"); this.battery = battery; notifyStateChanged(); }
    public int getRange() { return range; }
    public void setRange(int range) { markChanged("range"); this.range = range; notifyStateChanged(); }
    public String getTirePressure() { return tirePressure; }
    public void setTirePressure(String tirePressure) { markChanged("tirePressure"); this.tirePressure = tirePressure; notifyStateChanged(); }

    // ===== ??? =====

    public String getDoorLockStatus() {
        return String.format("??????: %s, ??????: %s, ??????: %s, ??????: %s",
            driverDoorLocked ? "??????" : "??????",
            passengerDoorLocked ? "??????" : "??????",
            rearLeftDoorLocked ? "??????" : "??????",
            rearRightDoorLocked ? "??????" : "??????");
    }

    public void setDoorLocked(String position, boolean locked) {
        switch (position) {
            case "driver": markChanged("door_driver"); driverDoorLocked = locked; break;
            case "passenger": markChanged("door_passenger"); passengerDoorLocked = locked; break;
            case "rear_left": markChanged("door_rear_left"); rearLeftDoorLocked = locked; break;
            case "rear_right": markChanged("door_rear_right"); rearRightDoorLocked = locked; break;
            case "all":
                markChanged("door_driver");
                markChanged("door_passenger");
                markChanged("door_rear_left");
                markChanged("door_rear_right");
                driverDoorLocked = locked;
                passengerDoorLocked = locked;
                rearLeftDoorLocked = locked;
                rearRightDoorLocked = locked;
                break;
        }
        notifyStateChanged();
    }

    public boolean isDoorLocked(String position) {
        switch (position) {
            case "driver": return driverDoorLocked;
            case "passenger": return passengerDoorLocked;
            case "rear_left": return rearLeftDoorLocked;
            case "rear_right": return rearRightDoorLocked;
            default: return false;
        }
    }

    // ===== ??? =====

    public String getWindowStatus() {
        return String.format("??????: %s, ??????: %s, ??????: %s, ??????: %s",
            windowDesc(frontLeftWindowOpen, frontLeftWindowPercent),
            windowDesc(frontRightWindowOpen, frontRightWindowPercent),
            windowDesc(rearLeftWindowOpen, rearLeftWindowPercent),
            windowDesc(rearRightWindowOpen, rearRightWindowPercent));
    }

    public void setWindow(String position, boolean open, int percentage) {
        switch (position) {
            case "front_left":
                markChanged("window_front_left");
                frontLeftWindowOpen = open; frontLeftWindowPercent = percentage; break;
            case "front_right":
                markChanged("window_front_right");
                frontRightWindowOpen = open; frontRightWindowPercent = percentage; break;
            case "rear_left":
                markChanged("window_rear_left");
                rearLeftWindowOpen = open; rearLeftWindowPercent = percentage; break;
            case "rear_right":
                markChanged("window_rear_right");
                rearRightWindowOpen = open; rearRightWindowPercent = percentage; break;
            case "all":
                markChanged("window_front_left");
                markChanged("window_front_right");
                markChanged("window_rear_left");
                markChanged("window_rear_right");
                frontLeftWindowOpen = open; frontLeftWindowPercent = percentage;
                frontRightWindowOpen = open; frontRightWindowPercent = percentage;
                rearLeftWindowOpen = open; rearLeftWindowPercent = percentage;
                rearRightWindowOpen = open; rearRightWindowPercent = percentage;
                break;
        }
        notifyStateChanged();
    }

    private String windowDesc(boolean open, int percent) {
        if (!open) return "???";
        return percent >= 100 ? "???" : "???? + percent + "%";
    }

    // ===== ??? =====

    public String getSeatStatus() {
        return String.format("??????: ???%s, ???: %s; ??????: ???%s, ???: %s",
            driverSeatPosition, heatDesc(driverSeatHeating),
            passengerSeatPosition, heatDesc(passengerSeatHeating));
    }

    public void setSeatHeating(String position, int level) {
        if ("driver".equals(position)) { markChanged("seatHeating_driver"); driverSeatHeating = level; }
        else { markChanged("seatHeating_passenger"); passengerSeatHeating = level; }
        notifyStateChanged();
    }

    public void setSeatPosition(String position, String pos) {
        if ("driver".equals(position)) { markChanged("seatPosition_driver"); driverSeatPosition = pos; }
        else { markChanged("seatPosition_passenger"); passengerSeatPosition = pos; }
        notifyStateChanged();
    }

    private String heatDesc(int level) { return level == 0 ? "???" : level + "??; }

    // ===== ??? =====

    public String getWiperStatus() {
        return "????? " + frontWiper + ", ????? " + rearWiper;
    }

    public void setWiper(String position, String mode) {
        if ("front".equals(position)) { markChanged("wiper_front"); frontWiper = mode; }
        else { markChanged("wiper_rear"); rearWiper = mode; }
        notifyStateChanged();
    }

    // ===== ??? =====

    public String getLightStatus() {
        return String.format("????? %s, ????? %s, ???: %s, ????? %s, ????? %s, ???: %s",
            onOff(lowBeamOn), onOff(highBeamOn), onOff(fogLightOn),
            onOff(positionLampOn), onOff(interiorLightOn), onOff(hazardLightOn));
    }

    public void setLight(String light, boolean on) {
        switch (light) {
            case "low_beam": markChanged("light_low_beam"); lowBeamOn = on; break;
            case "high_beam": markChanged("light_high_beam"); highBeamOn = on; break;
            case "fog": markChanged("light_fog"); fogLightOn = on; break;
            case "position_lamp": markChanged("light_position_lamp"); positionLampOn = on; break;
            case "interior": markChanged("light_interior"); interiorLightOn = on; break;
            case "hazard": markChanged("light_hazard"); hazardLightOn = on; break;
        }
        notifyStateChanged();
    }

    public boolean isLightOn(String light) {
        switch (light) {
            case "low_beam": return lowBeamOn;
            case "high_beam": return highBeamOn;
            case "fog": return fogLightOn;
            case "position_lamp": return positionLampOn;
            case "interior": return interiorLightOn;
            case "hazard": return hazardLightOn;
            default: return false;
        }
    }

    private String onOff(boolean on) { return on ? "???? : "???"; }

    // ===== ?????=====

    public String getMirrorStatus() {
        return String.format("??????: %s, %s; ??????: %s, %s",
            leftMirrorFolded ? "???" : "???", leftMirrorHeating ? "??????? : "??????",
            rightMirrorFolded ? "???" : "???", rightMirrorHeating ? "??????? : "??????");
    }

    public void setMirrorFold(String side, boolean folded) {
        if ("left".equals(side) || "both".equals(side)) { markChanged("mirrorFold_left"); leftMirrorFolded = folded; }
        if ("right".equals(side) || "both".equals(side)) { markChanged("mirrorFold_right"); rightMirrorFolded = folded; }
        notifyStateChanged();
    }

    public void setMirrorHeating(String side, boolean on) {
        if ("left".equals(side) || "both".equals(side)) { markChanged("mirrorHeating_left"); leftMirrorHeating = on; }
        if ("right".equals(side) || "both".equals(side)) { markChanged("mirrorHeating_right"); rightMirrorHeating = on; }
        notifyStateChanged();
    }

    private String foldDesc(boolean folded) { return folded ? "???" : "???"; }

    // ===== ??? =====
    private boolean acOn = false;
    private int acTemperature = 24;
    private String acMode = "auto";
    private int acFanSpeed = 3;

    public boolean isAcOn() { return acOn; }
    public void setAcOn(boolean acOn) { markChanged("acOn"); this.acOn = acOn; notifyStateChanged(); }
    public int getAcTemperature() { return acTemperature; }
    public void setAcTemperature(int acTemperature) { markChanged("acTemperature"); this.acTemperature = acTemperature; notifyStateChanged(); }
    public String getAcMode() { return acMode; }
    public void setAcMode(String acMode) { markChanged("acMode"); this.acMode = acMode; notifyStateChanged(); }
    public int getAcFanSpeed() { return acFanSpeed; }
    public void setAcFanSpeed(int acFanSpeed) { markChanged("acFanSpeed"); this.acFanSpeed = acFanSpeed; notifyStateChanged(); }

    public String getAcText() {
        if (!acOn) return "??? ???";
        String modeDesc;
        switch (acMode) {
            case "cooling": modeDesc = "???"; break;
            case "heating": modeDesc = "???"; break;
            case "ventilation": modeDesc = "???"; break;
            default: modeDesc = "???"; break;
        }
        return String.format("??? %s, %d\u00b0C, %s, ???%d??,
            acOn ? "???? : "???", acTemperature, modeDesc, acFanSpeed);
    }

    // ===== ??? getter =====
    public String getBatteryText() { return "??? " + battery + "%"; }
    public String getRangeText() { return "??? " + range + "km"; }
    public String getTireText() { return "??? " + tirePressure; }

    public String getDoorText(int index) {
        String[] names = {"??????", "??????", "??????", "??????"};
        boolean[] states = {driverDoorLocked, passengerDoorLocked, rearLeftDoorLocked, rearRightDoorLocked};
        return names[index] + " " + (states[index] ? "??????" : "??????");
    }

    public String getWindowText(int index) {
        String[] names = {"??????", "??????", "??????", "??????"};
        boolean[] open = {frontLeftWindowOpen, frontRightWindowOpen, rearLeftWindowOpen, rearRightWindowOpen};
        int[] pct = {frontLeftWindowPercent, frontRightWindowPercent, rearLeftWindowPercent, rearRightWindowPercent};
        if (!open[index]) return names[index] + " ???";
        return names[index] + " " + (pct[index] >= 100 ? "???" : "???? + pct[index] + "%");
    }

    public String getSeatText(int index) {
        if (index == 0) return "?????? " + driverSeatPosition;
        return "?????? " + passengerSeatPosition;
    }

    public String getWiperText(int index) {
        if (index == 0) return "?????" + frontWiper;
        return "?????" + rearWiper;
    }

    public String getLightText(int index) {
        String[] names = {"?????, "?????, "???", "?????, "?????, "???"};
        boolean[] states = {lowBeamOn, highBeamOn, fogLightOn, positionLampOn, interiorLightOn, hazardLightOn};
        return names[index] + " " + (states[index] ? "???? : "???");
    }

    public String getMirrorText(int index) {
        if (index == 0) return "?????? " + (leftMirrorFolded ? "???" : "???");
        return "?????? " + (rightMirrorFolded ? "???" : "???");
    }
}

