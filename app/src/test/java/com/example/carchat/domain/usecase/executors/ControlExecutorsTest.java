package com.example.carchat.domain.usecase.executors;

import static org.junit.Assert.*;
import com.example.carchat.domain.model.ToolResult;
import com.example.carchat.domain.model.VehicleState;
import org.junit.Before;
import org.junit.Test;

public class ControlExecutorsTest {

    private VehicleState state;

    @Before
    public void setUp() {
        state = new VehicleState();
    }

    @Test
    public void doorControlUnlockDriver() throws Exception {
        DoorControlExecutor e = new DoorControlExecutor(state);
        ToolResult r = e.execute("{\"position\":\"driver\",\"action\":\"unlock\"}");
        assertEquals(ToolResult.Status.SUCCESS, r.getStatus());
        assertFalse(state.isDoorLocked("driver"));
    }

    @Test
    public void doorControlLockAll() throws Exception {
        DoorControlExecutor e = new DoorControlExecutor(state);
        state.setDoorLocked("all", false);
        e.execute("{\"position\":\"all\",\"action\":\"lock\"}");
        assertTrue(state.isDoorLocked("driver"));
        assertTrue(state.isDoorLocked("passenger"));
    }

    @Test
    public void windowControlOpen() throws Exception {
        WindowControlExecutor e = new WindowControlExecutor(state);
        e.execute("{\"position\":\"front_left\",\"action\":\"open\",\"percentage\":50}");
        assertTrue(state.getWindowStatus().contains("开启50%"));
    }

    @Test
    public void windowControlClose() throws Exception {
        WindowControlExecutor e = new WindowControlExecutor(state);
        e.execute("{\"position\":\"all\",\"action\":\"close\",\"percentage\":0}");
        assertFalse(state.getWindowStatus().contains("开启"));
    }

    @Test
    public void seatControlHeating() throws Exception {
        SeatControlExecutor e = new SeatControlExecutor(state);
        e.execute("{\"position\":\"driver\",\"action\":\"heating\",\"value\":3}");
        assertTrue(state.getSeatStatus().contains("加热: 3档"));
    }

    @Test
    public void seatControlCooling() throws Exception {
        SeatControlExecutor e = new SeatControlExecutor(state);
        state.setSeatHeating("driver", 3);
        e.execute("{\"position\":\"driver\",\"action\":\"cooling\"}");
        assertTrue(state.getSeatStatus().contains("加热: 关闭"));
    }

    @Test
    public void wiperControlFront() throws Exception {
        WiperControlExecutor e = new WiperControlExecutor(state);
        e.execute("{\"position\":\"front\",\"action\":\"high\"}");
        assertTrue(state.getWiperStatus().contains("前雨刷: high"));
    }

    @Test
    public void lightControlOn() throws Exception {
        LightControlExecutor e = new LightControlExecutor(state);
        e.execute("{\"light\":\"low_beam\",\"action\":\"on\"}");
        assertTrue(state.getLightStatus().contains("近光灯: 开启"));
    }

    @Test
    public void lightControlOff() throws Exception {
        LightControlExecutor e = new LightControlExecutor(state);
        e.execute("{\"light\":\"hazard\",\"action\":\"on\"}");
        e.execute("{\"light\":\"hazard\",\"action\":\"off\"}");
        assertTrue(state.getLightStatus().contains("双闪: 关闭"));
    }

    @Test
    public void mirrorControlFoldAndHeat() throws Exception {
        MirrorControlExecutor e = new MirrorControlExecutor(state);
        e.execute("{\"side\":\"both\",\"action\":\"fold\"}");
        e.execute("{\"side\":\"right\",\"action\":\"heat_on\"}");
        String s = state.getMirrorStatus();
        assertTrue(s.contains("折叠"));
        assertTrue(s.contains("加热开启"));
    }
}
