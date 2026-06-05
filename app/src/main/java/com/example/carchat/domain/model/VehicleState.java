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
    private final List<OnStateChangeListener> stateChangeListeners = new ArrayList<>();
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

    // 电量
    private int battery = 78;
    // 续航
    private int range = 320;
    // 胎压
    private String tirePressure = "正常";
    // 驾驶模式: ECO 节能模式
    private boolean ecoMode = false;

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

    // 后排座椅状态: 标准 / 收起
    private String rearLeftSeatState = "标准";
    private String rearRightSeatState = "标准";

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

    // 吸顶屏
    private boolean ceilingScreenOn = false;

    // 氛围灯: off / red / blue / green / purple / yellow / white
    private String ambientColor = "off";
    // 氛围灯模式: static / breathing / gradient
    private String ambientMode = "static";

    // 音效: off / white_noise / rain / ocean / stream / birdsong
    private String soundEffect = "off";

    // 后视镜
    private boolean leftMirrorFolded = false;
    private boolean rightMirrorFolded = false;
    private boolean leftMirrorHeating = false;
    private boolean rightMirrorHeating = false;

    // ===== 电量/续航/胎压 =====

    public int getBattery() { return battery; }
    public void setBattery(int battery) { markChanged("battery"); this.battery = battery; notifyStateChanged(); }
    public int getRange() { return range; }
    public void setRange(int range) { markChanged("range"); this.range = range; notifyStateChanged(); }
    public String getTirePressure() { return tirePressure; }
    public void setTirePressure(String tirePressure) { markChanged("tirePressure"); this.tirePressure = tirePressure; notifyStateChanged(); }
    public boolean isEcoMode() { return ecoMode; }
    public void setEcoMode(boolean ecoMode) { markChanged("ecoMode"); this.ecoMode = ecoMode; notifyStateChanged(); }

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
        if (!open) return "关闭";
        return percent >= 100 ? "全开" : "开启" + percent + "%";
    }

    // ===== 座椅 =====

    public String getSeatStatus() {
        return String.format("主驾座椅: 位置%s, 加热: %s; 副驾座椅: 位置%s, 加热: %s; 左后: %s, 右后: %s",
            driverSeatPosition, heatDesc(driverSeatHeating),
            passengerSeatPosition, heatDesc(passengerSeatHeating),
            rearLeftSeatState, rearRightSeatState);
    }

    public void setSeatHeating(String position, int level) {
        if ("driver".equals(position)) { markChanged("seatHeating_driver"); driverSeatHeating = level; }
        else { markChanged("seatHeating_passenger"); passengerSeatHeating = level; }
        notifyStateChanged();
    }

    public void setSeatPosition(String position, String pos) {
        if ("driver".equals(position)) { markChanged("seatPosition_driver"); driverSeatPosition = pos; }
        else if ("passenger".equals(position)) { markChanged("seatPosition_passenger"); passengerSeatPosition = pos; }
        else if ("rear_left".equals(position)) { markChanged("rearLeftSeat"); rearLeftSeatState = pos; }
        else if ("rear_right".equals(position)) { markChanged("rearRightSeat"); rearRightSeatState = pos; }
        else if ("rear_all".equals(position)) {
            markChanged("rearLeftSeat"); rearLeftSeatState = pos;
            markChanged("rearRightSeat"); rearRightSeatState = pos;
        }
        notifyStateChanged();
    }

    private String heatDesc(int level) { return level == 0 ? "关闭" : level + "档"; }

    // ===== 雨刷 =====

    public String getWiperStatus() {
        return "前雨刷: " + frontWiper + ", 后雨刷: " + rearWiper;
    }

    public void setWiper(String position, String mode) {
        if ("front".equals(position)) { markChanged("wiper_front"); frontWiper = mode; }
        else { markChanged("wiper_rear"); rearWiper = mode; }
        notifyStateChanged();
    }

    // ===== 灯光 =====

    public String getLightStatus() {
        return String.format("近光灯: %s, 远光灯: %s, 雾灯: %s, 示宽灯: %s, 车内灯: %s, 双闪: %s",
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

    private String onOff(boolean on) { return on ? "开启" : "关闭"; }

    // ===== 后视镜 =====

    public String getMirrorStatus() {
        return String.format("左后视镜: %s, %s; 右后视镜: %s, %s",
            leftMirrorFolded ? "折叠" : "正常", leftMirrorHeating ? "加热开启" : "加热关闭",
            rightMirrorFolded ? "折叠" : "正常", rightMirrorHeating ? "加热开启" : "加热关闭");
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

    private String foldDesc(boolean folded) { return folded ? "折叠" : "正常"; }

    // ===== 吸顶屏 =====

    public boolean isCeilingScreenOn() { return ceilingScreenOn; }
    public void setCeilingScreenOn(boolean on) { markChanged("ceilingScreenOn"); this.ceilingScreenOn = on; notifyStateChanged(); }

    // ===== 氛围灯 =====

    public String getAmbientColor() { return ambientColor; }
    public void setAmbientColor(String c) { markChanged("ambientColor"); this.ambientColor = c; notifyStateChanged(); }
    public String getAmbientMode() { return ambientMode; }
    public void setAmbientMode(String m) { markChanged("ambientMode"); this.ambientMode = m; notifyStateChanged(); }

    // ===== 音效 =====

    public String getSoundEffect() { return soundEffect; }
    public void setSoundEffect(String e) { markChanged("soundEffect"); this.soundEffect = e; notifyStateChanged(); }

    // ===== 空调 =====
    private boolean acOn = false;
    private int acTemperature = 24;
    private String acMode = "auto";
    private int acFanSpeed = 3;
    // 空调风向: face / feet / face_feet / defrost / avoid_people
    private String acAirflow = "face";

    public boolean isAcOn() { return acOn; }
    public void setAcOn(boolean acOn) { markChanged("acOn"); this.acOn = acOn; notifyStateChanged(); }
    public int getAcTemperature() { return acTemperature; }
    public void setAcTemperature(int acTemperature) { markChanged("acTemperature"); this.acTemperature = acTemperature; notifyStateChanged(); }
    public String getAcMode() { return acMode; }
    public void setAcMode(String acMode) { markChanged("acMode"); this.acMode = acMode; notifyStateChanged(); }
    public int getAcFanSpeed() { return acFanSpeed; }
    public void setAcFanSpeed(int acFanSpeed) { markChanged("acFanSpeed"); this.acFanSpeed = acFanSpeed; notifyStateChanged(); }
    public String getAcAirflow() { return acAirflow; }
    public void setAcAirflow(String acAirflow) { markChanged("acAirflow"); this.acAirflow = acAirflow; notifyStateChanged(); }

    public String getAcText() {
        String modeDesc;
        switch (acMode) {
            case "cooling": modeDesc = "制冷"; break;
            case "heating": modeDesc = "制热"; break;
            case "ventilation": modeDesc = "通风"; break;
            default: modeDesc = "自动"; break;
        }
        String airflowDesc;
        switch (acAirflow) {
            case "face": airflowDesc = "吹脸"; break;
            case "feet": airflowDesc = "吹脚"; break;
            case "face_feet": airflowDesc = "吹脸+吹脚"; break;
            case "defrost": airflowDesc = "前挡除雾"; break;
            case "avoid_people": airflowDesc = "避人模式"; break;
            default: airflowDesc = "吹脸"; break;
        }
        return String.format("空调 %s, %d\u00b0C, %s, 风量%d档, 风向: %s",
            acOn ? "开启" : "关闭", acTemperature, modeDesc, acFanSpeed, airflowDesc);
    }

    // ===== 音乐 =====
    private String songName = null;
    private String artist = null;
    private boolean isPlaying = false;

    public String getSongName() { return songName; }
    public void setSongName(String songName) {
        markChanged("songName");
        this.songName = songName;
        notifyStateChanged();
    }
    public String getArtist() { return artist; }
    public void setArtist(String artist) {
        markChanged("artist");
        this.artist = artist;
        notifyStateChanged();
    }
    public boolean isPlaying() { return isPlaying; }
    public void setPlaying(boolean playing) {
        markChanged("isPlaying");
        isPlaying = playing;
        notifyStateChanged();
    }

    public boolean hasMusic() {
        return isPlaying;
    }

    public String getMusicText() {
        String song = (songName != null && !songName.isEmpty()) ? songName : "晴天";
        String art = (artist != null && !artist.isEmpty()) ? artist : "周杰伦";
        return "\uD83C\uDFB5 " + song + " \u2014 " + art;
    }

    // ===== 导航 =====
    private String destination = null;
    private String distance = null;
    private String eta = null;
    private int navigationChangeVersion = 0;

    public String getDestination() { return destination; }
    public void setDestination(String destination) {
        markChanged("destination");
        this.destination = destination;
        markNavigationChanged();
        if (destination == null || destination.isEmpty()) {
            hasCoordinates = false;
        }
        notifyStateChanged();
    }
    public String getDistance() { return distance; }
    public void setDistance(String distance) {
        markChanged("distance");
        this.distance = distance;
        markNavigationChanged();
        notifyStateChanged();
    }
    public String getEta() { return eta; }
    public void setEta(String eta) {
        markChanged("eta");
        this.eta = eta;
        markNavigationChanged();
        notifyStateChanged();
    }

    public boolean hasNavi() {
        return destination != null && !destination.isEmpty();
    }

    public String getNaviText() {
        String dist = (distance != null && !distance.isEmpty()) ? distance : "5.8km";
        String time = (eta != null && !eta.isEmpty()) ? eta : "15min";
        return "\uD83E\uDDED " + destination + " \u00B7 " + dist + " \u00B7 " + time;
    }

    private double latitude = 0;
    private double longitude = 0;
    private boolean hasCoordinates = false;

    public double getLatitude() { return latitude; }
    public void setLatitude(double lat) { this.latitude = lat; this.hasCoordinates = true; markNavigationChanged(); }
    public double getLongitude() { return longitude; }
    public void setLongitude(double lon) { this.longitude = lon; this.hasCoordinates = true; markNavigationChanged(); }
    public boolean hasCoordinates() { return hasCoordinates; }
    public void clearCoordinates() { this.hasCoordinates = false; markNavigationChanged(); }
    public int getNavigationChangeVersion() { return navigationChangeVersion; }
    private void markNavigationChanged() { navigationChangeVersion++; }

    // ===== 逐行 getter =====
    public String getBatteryText() { return "电量 " + battery + "%"; }
    public String getRangeText() { return "续航 " + range + "km"; }
    public String getTireText() { return "胎压 " + tirePressure; }

    public String getDoorText(int index) {
        String[] names = {"主驾车门", "副驾车门", "左后车门", "右后车门"};
        boolean[] states = {driverDoorLocked, passengerDoorLocked, rearLeftDoorLocked, rearRightDoorLocked};
        return names[index] + " " + (states[index] ? "关闭已锁" : "关闭解锁");
    }

    public String getWindowText(int index) {
        String[] names = {"主驾车窗", "副驾车窗", "左后车窗", "右后车窗"};
        boolean[] open = {frontLeftWindowOpen, frontRightWindowOpen, rearLeftWindowOpen, rearRightWindowOpen};
        int[] pct = {frontLeftWindowPercent, frontRightWindowPercent, rearLeftWindowPercent, rearRightWindowPercent};
        if (!open[index]) return names[index] + " 关闭";
        return names[index] + " " + (pct[index] >= 100 ? "全开" : "开启" + pct[index] + "%");
    }

    public String getSeatText(int index) {
        if (index == 0) return "主驾座椅 " + driverSeatPosition;
        return "副驾座椅 " + passengerSeatPosition;
    }

    public String getWiperText(int index) {
        if (index == 0) return "前雨刷 " + frontWiper;
        return "后雨刷 " + rearWiper;
    }

    public String getLightText(int index) {
        String[] names = {"近光灯", "远光灯", "雾灯", "示宽灯", "车内灯", "双闪"};
        boolean[] states = {lowBeamOn, highBeamOn, fogLightOn, positionLampOn, interiorLightOn, hazardLightOn};
        return names[index] + " " + (states[index] ? "开启" : "关闭");
    }

    public String getMirrorText(int index) {
        if (index == 0) return "左后视镜 " + (leftMirrorFolded ? "折叠" : "正常");
        return "右后视镜 " + (rightMirrorFolded ? "折叠" : "正常");
    }
}
