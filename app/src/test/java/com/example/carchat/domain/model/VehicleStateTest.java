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
}
