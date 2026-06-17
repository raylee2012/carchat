package com.example.carchat.ui.chat;

import static org.junit.Assert.*;

import java.util.ArrayList;

import org.junit.Test;

public class MessageAdapterTest {

    @Test
    public void parseNaviContent_returnsNullForMalformedContent() {
        assertNull(MessageAdapter.parseNaviContent(null));
        assertNull(MessageAdapter.parseNaviContent("bad-content"));
        assertNull(MessageAdapter.parseNaviContent("机场|30km|35min|31.2|121.5|8|"));
        assertNull(MessageAdapter.parseNaviContent("机场|30km|35min|not-lat|121.5|8|25"));
    }

    @Test
    public void parseNaviContent_parsesValidContent() {
        MessageAdapter.NaviConfirmData data =
            MessageAdapter.parseNaviContent("机场|30km|35min|31.2|121.5|8|25");

        assertNotNull(data);
        assertEquals("机场", data.dest);
        assertEquals("30km", data.dist);
        assertEquals("35min", data.eta);
        assertEquals(31.2, data.lat, 0.001);
        assertEquals(121.5, data.lon, 0.001);
        assertEquals(8, data.battery);
        assertEquals(25, data.range);
    }

    @Test
    public void naviConfirmCancelState_isRememberedByMessageIdInMemory() {
        MessageAdapter adapter = new MessageAdapter(new ArrayList<>(), null);

        assertFalse(adapter.isNaviConfirmCanceled("message-1"));
        adapter.markNaviConfirmCanceled("message-1");

        assertTrue(adapter.isNaviConfirmCanceled("message-1"));
        assertFalse(adapter.isNaviConfirmCanceled("message-2"));
    }
}
