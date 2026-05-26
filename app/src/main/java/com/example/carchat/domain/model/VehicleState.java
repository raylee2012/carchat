package com.example.carchat.domain.model;

import javax.inject.Inject;
import javax.inject.Singleton;

@Singleton
public class VehicleState {

    @Inject
    public VehicleState() {}

    // 电量
    private int battery = 78;
    // 续航
    private int range = 320;
    // 胎压
    private String tirePressure = "正常";

    // 车门锁状态: true=已锁
    private boolean driverDoorLocked = true;
    private boolean passengerDoorLocked = true;
    private boolean rearLeftDoorLocked = true;
    private boolean rearRightDoorLocked = true;

    // 车窗状态: false=关闭, percentage=开度
    private boolean frontLeftWindowOpen = false;
    private int frontLeftWindowPercent = 0;
    private boolean frontRightWindowOpen = false;
    private int frontRightWindowPercent = 0;
    private boolean rearLeftWindowOpen = false;
    private int rearLeftWindowPercent = 0;
    private boolean rearRightWindowOpen = false;
    private int rearRightWindowPercent = 0;

    // 座椅: 加热档位 0=关闭
    private String driverSeatPosition = "标准";
    private int driverSeatHeating = 0;
    private String passengerSeatPosition = "标准";
    private int passengerSeatHeating = 0;

    // 雨刷
    private String frontWiper = "关闭";
    private String rearWiper = "关闭";

    // 灯光
    private boolean lowBeamOn = false;
    private boolean highBeamOn = false;
    private boolean fogLightOn = false;
    private boolean positionLampOn = false;
    private boolean interiorLightOn = false;
    private boolean hazardLightOn = false;

    // 后视镜
    private boolean leftMirrorFolded = false;
    private boolean rightMirrorFolded = false;
    private boolean leftMirrorHeating = false;
    private boolean rightMirrorHeating = false;

    // ===== 电量/续航/胎压 =====

    public int getBattery() { return battery; }
    public void setBattery(int battery) { this.battery = battery; }
    public int getRange() { return range; }
    public void setRange(int range) { this.range = range; }
    public String getTirePressure() { return tirePressure; }
    public void setTirePressure(String tirePressure) { this.tirePressure = tirePressure; }

    // ===== 车门 =====

    public String getDoorLockStatus() {
        return String.format("主驾车门: %s, 副驾车门: %s, 左后车门: %s, 右后车门: %s",
            driverDoorLocked ? "关闭已锁" : "关闭解锁",
            passengerDoorLocked ? "关闭已锁" : "关闭解锁",
            rearLeftDoorLocked ? "关闭已锁" : "关闭解锁",
            rearRightDoorLocked ? "关闭已锁" : "关闭解锁");
    }

    public void setDoorLocked(String position, boolean locked) {
        switch (position) {
            case "driver": driverDoorLocked = locked; break;
            case "passenger": passengerDoorLocked = locked; break;
            case "rear_left": rearLeftDoorLocked = locked; break;
            case "rear_right": rearRightDoorLocked = locked; break;
            case "all":
                driverDoorLocked = locked;
                passengerDoorLocked = locked;
                rearLeftDoorLocked = locked;
                rearRightDoorLocked = locked;
                break;
        }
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

    // ===== 车窗 =====

    public String getWindowStatus() {
        return String.format("主驾车窗: %s, 副驾车窗: %s, 左后车窗: %s, 右后车窗: %s",
            windowDesc(frontLeftWindowOpen, frontLeftWindowPercent),
            windowDesc(frontRightWindowOpen, frontRightWindowPercent),
            windowDesc(rearLeftWindowOpen, rearLeftWindowPercent),
            windowDesc(rearRightWindowOpen, rearRightWindowPercent));
    }

    public void setWindow(String position, boolean open, int percentage) {
        switch (position) {
            case "front_left":
                frontLeftWindowOpen = open; frontLeftWindowPercent = percentage; break;
            case "front_right":
                frontRightWindowOpen = open; frontRightWindowPercent = percentage; break;
            case "rear_left":
                rearLeftWindowOpen = open; rearLeftWindowPercent = percentage; break;
            case "rear_right":
                rearRightWindowOpen = open; rearRightWindowPercent = percentage; break;
            case "all":
                frontLeftWindowOpen = open; frontLeftWindowPercent = percentage;
                frontRightWindowOpen = open; frontRightWindowPercent = percentage;
                rearLeftWindowOpen = open; rearLeftWindowPercent = percentage;
                rearRightWindowOpen = open; rearRightWindowPercent = percentage;
                break;
        }
    }

    private String windowDesc(boolean open, int percent) {
        if (!open) return "关闭";
        return percent >= 100 ? "全开" : "开启" + percent + "%";
    }

    // ===== 座椅 =====

    public String getSeatStatus() {
        return String.format("主驾座椅: 位置%s, 加热: %s; 副驾座椅: 位置%s, 加热: %s",
            driverSeatPosition, heatDesc(driverSeatHeating),
            passengerSeatPosition, heatDesc(passengerSeatHeating));
    }

    public void setSeatHeating(String position, int level) {
        if ("driver".equals(position)) driverSeatHeating = level;
        else passengerSeatHeating = level;
    }

    public void setSeatPosition(String position, String pos) {
        if ("driver".equals(position)) driverSeatPosition = pos;
        else passengerSeatPosition = pos;
    }

    private String heatDesc(int level) { return level == 0 ? "关闭" : level + "档"; }

    // ===== 雨刷 =====

    public String getWiperStatus() {
        return "前雨刷: " + frontWiper + ", 后雨刷: " + rearWiper;
    }

    public void setWiper(String position, String mode) {
        if ("front".equals(position)) frontWiper = mode;
        else rearWiper = mode;
    }

    // ===== 灯光 =====

    public String getLightStatus() {
        return String.format("近光灯: %s, 远光灯: %s, 雾灯: %s, 示宽灯: %s, 车内灯: %s, 双闪: %s",
            onOff(lowBeamOn), onOff(highBeamOn), onOff(fogLightOn),
            onOff(positionLampOn), onOff(interiorLightOn), onOff(hazardLightOn));
    }

    public void setLight(String light, boolean on) {
        switch (light) {
            case "low_beam": lowBeamOn = on; break;
            case "high_beam": highBeamOn = on; break;
            case "fog": fogLightOn = on; break;
            case "position_lamp": positionLampOn = on; break;
            case "interior": interiorLightOn = on; break;
            case "hazard": hazardLightOn = on; break;
        }
    }

    private String onOff(boolean on) { return on ? "开启" : "关闭"; }

    // ===== 后视镜 =====

    public String getMirrorStatus() {
        return String.format("左后视镜: %s, %s; 右后视镜: %s, %s",
            leftMirrorFolded ? "折叠" : "正常", leftMirrorHeating ? "加热开启" : "加热关闭",
            rightMirrorFolded ? "折叠" : "正常", rightMirrorHeating ? "加热开启" : "加热关闭");
    }

    public void setMirrorFold(String side, boolean folded) {
        if ("left".equals(side) || "both".equals(side)) leftMirrorFolded = folded;
        if ("right".equals(side) || "both".equals(side)) rightMirrorFolded = folded;
    }

    public void setMirrorHeating(String side, boolean on) {
        if ("left".equals(side) || "both".equals(side)) leftMirrorHeating = on;
        if ("right".equals(side) || "both".equals(side)) rightMirrorHeating= on;
    }

    private String foldDesc(boolean folded) { return folded ? "折叠" : "正常"; }
}
