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
        when(state.getDestination()).thenReturn("\u673a\u573a");
        when(state.getDistance()).thenReturn(null);
        when(state.getEta()).thenReturn(null);
        when(state.hasCoordinates()).thenReturn(false);
        when(state.getBattery()).thenReturn(8);
        when(state.getRange()).thenReturn(25);
        NavigationExecutor executor = new NavigationExecutor(state);

        ToolResult result = executor.execute("{\"action\":\"start\",\"destination\":\"\u673a\u573a\"}");

        assertEquals(ToolResult.Status.SUCCESS, result.getStatus());
        assertTrue(result.getContent().contains("\u7535\u91cf"));
        assertTrue(result.getContent().contains("\u5efa\u8bae\u5148"));
    }

    @Test
    public void navigationWithCoordinatesDoesNotAppendDefaultDistanceAndEta() {
        VehicleState state = mock(VehicleState.class);
        when(state.getDestination()).thenReturn("\u9ec4\u9e64\u697c");
        when(state.getDistance()).thenReturn(null);
        when(state.getEta()).thenReturn(null);
        when(state.hasCoordinates()).thenReturn(true);
        when(state.getBattery()).thenReturn(80);
        when(state.getRange()).thenReturn(300);
        NavigationExecutor executor = new NavigationExecutor(state);

        ToolResult result = executor.execute(
            "{\"action\":\"start\",\"destination\":\"\u9ec4\u9e64\u697c\",\"lat\":30.5466,\"lon\":114.3025}");

        assertEquals(ToolResult.Status.SUCCESS, result.getStatus());
        assertTrue(result.getContent().contains("\u9ec4\u9e64\u697c"));
        assertTrue(result.getContent().contains("\u5750\u6807\u5df2\u8bb0\u5f55"));
        assertFalse(result.getContent().contains("5.8km"));
        assertFalse(result.getContent().contains("15min"));
        assertFalse(result.getContent().contains("15 \u5206\u949f"));
    }
}
