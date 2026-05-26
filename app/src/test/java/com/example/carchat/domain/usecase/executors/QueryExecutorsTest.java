package com.example.carchat.domain.usecase.executors;

import static org.junit.Assert.*;
import com.example.carchat.domain.model.ToolResult;
import com.example.carchat.domain.model.VehicleState;
import org.junit.Before;
import org.junit.Test;

public class QueryExecutorsTest {

    private VehicleState state;

    @Before
    public void setUp() {
        state = new VehicleState();
    }

    @Test
    public void queryBatteryStatus() throws Exception {
        QueryBatteryStatusExecutor e = new QueryBatteryStatusExecutor(state);
        ToolResult r = e.execute("{}");
        assertEquals(ToolResult.Status.SUCCESS, r.getStatus());
        assertTrue(r.getContent().contains("78%"));
    }

    @Test
    public void queryRangeStatus() throws Exception {
        QueryRangeStatusExecutor e = new QueryRangeStatusExecutor(state);
        ToolResult r = e.execute("{}");
        assertTrue(r.getContent().contains("320km"));
    }

    @Test
    public void queryTireStatus() throws Exception {
        QueryTireStatusExecutor e = new QueryTireStatusExecutor(state);
        ToolResult r = e.execute("{}");
        assertTrue(r.getContent().contains("正常"));
    }

    @Test
    public void queryDoorStatus() throws Exception {
        QueryDoorStatusExecutor e = new QueryDoorStatusExecutor(state);
        ToolResult r = e.execute("{}");
        assertTrue(r.getContent().contains("主驾车门"));
    }

    @Test
    public void queryWindowStatus() throws Exception {
        QueryWindowStatusExecutor e = new QueryWindowStatusExecutor(state);
        ToolResult r = e.execute("{}");
        assertTrue(r.getContent().contains("主驾车窗"));
    }

    @Test
    public void querySeatStatus() throws Exception {
        QuerySeatStatusExecutor e = new QuerySeatStatusExecutor(state);
        ToolResult r = e.execute("{}");
        assertTrue(r.getContent().contains("位置标准"));
    }

    @Test
    public void queryWiperStatus() throws Exception {
        QueryWiperStatusExecutor e = new QueryWiperStatusExecutor(state);
        ToolResult r = e.execute("{}");
        assertTrue(r.getContent().contains("前雨刷"));
    }

    @Test
    public void queryLightStatus() throws Exception {
        QueryLightStatusExecutor e = new QueryLightStatusExecutor(state);
        ToolResult r = e.execute("{}");
        assertTrue(r.getContent().contains("近光灯"));
    }

    @Test
    public void queryMirrorStatus() throws Exception {
        QueryMirrorStatusExecutor e = new QueryMirrorStatusExecutor(state);
        ToolResult r = e.execute("{}");
        assertTrue(r.getContent().contains("后视镜"));
    }
}
