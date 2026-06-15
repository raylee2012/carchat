package com.example.carchat.ui.floatpanel;

import static org.junit.Assert.assertEquals;

import org.junit.Test;

public class ChatCardViewScrollTest {

    @Test
    public void calculateScrollToBottomDelta_returnsRemainingDistance() {
        int delta = ChatCardView.calculateScrollToBottomDelta(1200, 500, 300);

        assertEquals(400, delta);
    }

    @Test
    public void calculateScrollToBottomDelta_returnsZeroWhenAlreadyAtBottom() {
        int delta = ChatCardView.calculateScrollToBottomDelta(1200, 500, 700);

        assertEquals(0, delta);
    }

    @Test
    public void calculateScrollToBottomDelta_returnsZeroWhenContentFits() {
        int delta = ChatCardView.calculateScrollToBottomDelta(400, 500, 0);

        assertEquals(0, delta);
    }

    @Test
    public void calculateScrollToBottomDelta_onlyScrollsNewlyAddedHeight() {
        int delta = ChatCardView.calculateScrollToBottomDelta(1240, 500, 700);

        assertEquals(40, delta);
    }
}
