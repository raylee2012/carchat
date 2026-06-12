package com.example.carchat.domain.usecase.executors;

import static org.junit.Assert.*;
import static org.mockito.Mockito.*;

import com.example.carchat.domain.model.ToolResult;
import com.example.carchat.domain.model.VehicleState;
import org.junit.Test;

public class NavigationExecutorTest {

    @Test
    public void navigationLowBatteryWarningWithoutCoordinates() {
        VehicleState state = mock(VehicleState.class);
        when(state.getDestination()).thenReturn("机场");
        when(state.getDistance()).thenReturn(null);
        when(state.getEta()).thenReturn(null);
        when(state.hasCoordinates()).thenReturn(false);
        when(state.getBattery()).thenReturn(8);
        when(state.getRange()).thenReturn(25);
        NavigationExecutor executor = new NavigationExecutor(state);

        ToolResult result = executor.execute("{\"action\":\"start\",\"destination\":\"机场\"}");

        assertEquals(ToolResult.Status.SUCCESS, result.getStatus());
        assertTrue(result.getContent().contains("电量"));
        assertTrue(result.getContent().contains("建议先"));
    }

    @Test
    public void navigationWithCoordinatesDoesNotAppendDefaultDistanceAndEta() {
        VehicleState state = mock(VehicleState.class);
        when(state.getDestination()).thenReturn("黄鹤楼");
        when(state.getDistance()).thenReturn(null);
        when(state.getEta()).thenReturn(null);
        when(state.hasCoordinates()).thenReturn(true);
        when(state.getBattery()).thenReturn(80);
        when(state.getRange()).thenReturn(300);
        NavigationExecutor executor = new NavigationExecutor(state);

        ToolResult result = executor.execute(
            "{\"action\":\"start\",\"destination\":\"黄鹤楼\",\"lat\":30.5466,\"lon\":114.3025}");

        assertEquals(ToolResult.Status.SUCCESS, result.getStatus());
        assertTrue(result.getContent().contains("黄鹤楼"));
        assertTrue(result.getContent().contains("坐标已记录"));
        assertFalse(result.getContent().contains("5.8km"));
        assertFalse(result.getContent().contains("15min"));
        assertFalse(result.getContent().contains("15 分钟"));
    }
}
