package com.example.carchat.domain.model;

import static org.junit.Assert.*;
import org.junit.Before;
import org.junit.Test;

public class VehicleStateTest {

    private VehicleState state;

    @Before
    public void setUp() {
        state = new VehicleState();
    }

    @Test
    public void defaultBatteryIs78() {
        assertEquals(78, state.getBattery());
    }

    @Test
    public void defaultRangeIs320() {
        assertEquals(320, state.getRange());
    }

    @Test
    public void defaultTirePressureIsNormal() {
        assertEquals("正常", state.getTirePressure());
    }

    @Test
    public void defaultDoorStatus() {
        assertTrue(state.getDoorLockStatus().contains("关闭已锁"));
    }

    @Test
    public void setAndGetDoorLocked() {
        state.setDoorLocked("driver", false);
        assertFalse(state.isDoorLocked("driver"));
        String status = state.getDoorLockStatus();
        assertTrue(status.contains("关闭解锁"));
    }

    @Test
    public void setAllDoorsLocked() {
        state.setDoorLocked("all", true);
        assertTrue(state.getDoorLockStatus().contains("关闭已锁"));
    }

    @Test
    public void defaultWindowStatusAllClosed() {
        String status = state.getWindowStatus();
        assertTrue(status.contains("关闭"));
    }

    @Test
    public void setAndGetWindow() {
        state.setWindow("front_left", true, 50);
        String status = state.getWindowStatus();
        assertTrue(status.contains("开启50%"));
    }

    @Test
    public void setAllWindows() {
        state.setWindow("all", true, 100);
        String status = state.getWindowStatus();
        assertTrue(status.contains("全开"));
    }

    @Test
    public void closeWindow() {
        state.setWindow("front_left", true, 50);
        state.setWindow("front_left", false, 0);
        String status = state.getWindowStatus();
        assertTrue(status.contains("关闭"));
    }

    @Test
    public void defaultSeatStatus() {
        String status = state.getSeatStatus();
        assertTrue(status.contains("位置标准"));
        assertTrue(status.contains("加热: 关闭"));
    }

    @Test
    public void setSeatHeating() {
        state.setSeatHeating("driver", 2);
        String status = state.getSeatStatus();
        assertTrue(status.contains("加热: 2档"));
    }

    @Test
    public void setSeatPosition() {
        state.setSeatPosition("passenger", "前移5");
        String status = state.getSeatStatus();
        assertTrue(status.contains("前移5"));
    }

    @Test
    public void defaultWiperStatus() {
        String status = state.getWiperStatus();
        assertTrue(status.contains("关闭"));
    }

    @Test
    public void setWiper() {
        state.setWiper("front", "high");
        String status = state.getWiperStatus();
        assertTrue(status.contains("high"));
    }

    @Test
    public void defaultLightStatus() {
        String status = state.getLightStatus();
        assertTrue(status.contains("关闭"));
    }

    @Test
    public void setLight() {
        state.setLight("low_beam", true);
        String status = state.getLightStatus();
        assertTrue(status.contains("近光灯: 开启"));
    }

    @Test
    public void setHazardLight() {
        state.setLight("hazard", true);
        String status = state.getLightStatus();
        assertTrue(status.contains("双闪: 开启"));
    }

    @Test
    public void defaultMirrorStatus() {
        String status = state.getMirrorStatus();
        assertTrue(status.contains("正常"));
        assertTrue(status.contains("加热关闭"));
    }

    @Test
    public void setMirrorFold() {
        state.setMirrorFold("left", true);
        String status = state.getMirrorStatus();
        assertTrue(status.contains("折叠"));
    }

    @Test
    public void setMirrorHeating() {
        state.setMirrorHeating("both", true);
        String status = state.getMirrorStatus();
        assertTrue(status.contains("加热开启"));
    }

    @Test
    public void setBatteryAndRange() {
        state.setBattery(50);
        state.setRange(200);
        assertEquals(50, state.getBattery());
        assertEquals(200, state.getRange());
    }

    @Test
    public void setTirePressureAbnormal() {
        state.setTirePressure("异常");
        assertEquals("异常", state.getTirePressure());
    }

    // ===== 空调 =====
    @Test
    public void defaultAcStatus() {
        assertEquals(24, state.getAcTemperature());
        assertFalse(state.isAcOn());
        assertEquals("auto", state.getAcMode());
        assertEquals(3, state.getAcFanSpeed());
    }

    @Test
    public void setAcControl() {
        state.setAcOn(true);
        state.setAcTemperature(26);
        state.setAcMode("heating");
        state.setAcFanSpeed(5);
        assertTrue(state.isAcOn());
        assertEquals(26, state.getAcTemperature());
        assertEquals("heating", state.getAcMode());
        assertEquals(5, state.getAcFanSpeed());
    }

    @Test
    public void acText() {
        assertTrue(state.getAcText().contains("24"));
        assertTrue(state.getAcText().contains("自动"));
    }

    // ===== 逐行 getter =====
    @Test
    public void batteryText() {
        assertTrue(state.getBatteryText().contains("78%"));
    }

    @Test
    public void rangeText() {
        assertTrue(state.getRangeText().contains("320km"));
    }

    @Test
    public void tireText() {
        assertTrue(state.getTireText().contains("正常"));
    }

    @Test
    public void doorTexts() {
        assertTrue(state.getDoorText(0).contains("主驾车门"));
        assertTrue(state.getDoorText(0).contains("关闭已锁"));
        assertTrue(state.getDoorText(1).contains("副驾车门"));
        assertTrue(state.getDoorText(2).contains("左后车门"));
        assertTrue(state.getDoorText(3).contains("右后车门"));
    }

    @Test
    public void doorTextUpdates() {
        state.setDoorLocked("driver", false);
        assertTrue(state.getDoorText(0).contains("关闭解锁"));
    }

    @Test
    public void windowTexts() {
        assertTrue(state.getWindowText(0).contains("主驾车窗"));
        assertTrue(state.getWindowText(1).contains("副驾车窗"));
        assertTrue(state.getWindowText(2).contains("左后车窗"));
        assertTrue(state.getWindowText(3).contains("右后车窗"));
        assertTrue(state.getWindowText(0).contains("关闭"));
    }

    @Test
    public void windowTextUpdates() {
        state.setWindow("front_left", true, 50);
        assertTrue(state.getWindowText(0).contains("开启50%"));
    }

    @Test
    public void seatTexts() {
        assertTrue(state.getSeatText(0).contains("主驾座椅"));
        assertTrue(state.getSeatText(0).contains("标准"));
        assertTrue(state.getSeatText(1).contains("副驾座椅"));
    }

    @Test
    public void wiperTexts() {
        assertTrue(state.getWiperText(0).contains("前雨刷"));
        assertTrue(state.getWiperText(1).contains("后雨刷"));
    }

    @Test
    public void lightTexts() {
        assertTrue(state.getLightText(0).contains("近光灯"));
        assertTrue(state.getLightText(1).contains("远光灯"));
        assertTrue(state.getLightText(2).contains("雾灯"));
        assertTrue(state.getLightText(3).contains("示宽灯"));
        assertTrue(state.getLightText(4).contains("车内灯"));
        assertTrue(state.getLightText(5).contains("双闪"));
    }

    @Test
    public void mirrorTexts() {
        assertTrue(state.getMirrorText(0).contains("左后视镜"));
        assertTrue(state.getMirrorText(0).contains("正常"));
        assertTrue(state.getMirrorText(1).contains("右后视镜"));
    }

    // ===== Listener =====
    @Test
    public void listenerNotifiedOnStateChange() {
        final boolean[] called = {false};
        state.setOnStateChangeListener(() -> called[0] = true);
        state.setBattery(50);
        assertTrue(called[0]);
    }

    @Test
    public void listenerNotifiedOnDoorChange() {
        final boolean[] called = {false};
        state.setOnStateChangeListener(() -> called[0] = true);
        state.setDoorLocked("driver", false);
        assertTrue(called[0]);
    }

    @Test
    public void listenerNotifiedOnAcChange() {
        final boolean[] called = {false};
        state.setOnStateChangeListener(() -> called[0] = true);
        state.setAcTemperature(20);
        assertTrue(called[0]);
    }

    @Test
    public void changeTracking_singleField() {
        state.clearLastChangedFields();
        state.setBattery(50);
        java.util.List<String> changed = state.getLastChangedFields();
        assertEquals(1, changed.size());
        assertTrue(changed.contains("battery"));
    }

    @Test
    public void changeTracking_multipleFields() {
        state.clearLastChangedFields();
        state.setBattery(50);
        state.setAcOn(true);
        java.util.List<String> changed = state.getLastChangedFields();
        assertEquals(2, changed.size());
        assertTrue(changed.contains("battery"));
        assertTrue(changed.contains("acOn"));
    }

    @Test
    public void changeTracking_clear() {
        state.setBattery(50);
        state.clearLastChangedFields();
        assertTrue(state.getLastChangedFields().isEmpty());
    }

    @Test
    public void changeTracking_noDuplicate() {
        state.clearLastChangedFields();
        state.setBattery(50);
        state.setBattery(60);
        assertEquals(1, state.getLastChangedFields().size());
    }
}
