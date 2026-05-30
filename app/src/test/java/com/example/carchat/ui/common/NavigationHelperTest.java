package com.example.carchat.ui.common;

import static org.junit.Assert.*;

import org.junit.Test;

public class NavigationHelperTest {

    @Test
    public void buildAmapAppUri_usesAmapSchemeAndDestinationCoordinates() {
        String uri = NavigationHelper.buildAmapAppUri("\u4e0a\u6d77\u8679\u6865", 31.2, 121.5);

        assertTrue(uri.startsWith("amapuri://route/plan?"));
        assertTrue(uri.contains("dlat=31.2"));
        assertTrue(uri.contains("dlon=121.5"));
        assertTrue(uri.contains("dname=%E4%B8%8A%E6%B5%B7%E8%99%B9%E6%A1%A5"));
    }

    @Test
    public void buildAmapWebUri_usesLonLatOrderForFallback() {
        String uri = NavigationHelper.buildAmapWebUri("\u4e0a\u6d77\u8679\u6865", 31.2, 121.5);

        assertEquals(
            "https://uri.amap.com/navigation?to=121.5,31.2,%E4%B8%8A%E6%B5%B7%E8%99%B9%E6%A1%A5",
            uri);
    }
}
