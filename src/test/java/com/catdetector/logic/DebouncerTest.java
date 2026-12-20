package com.catdetector.logic;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DebouncerTest {

    @Test
    void flipsOnlyAfterEnoughConsecutiveFrames() {
        Debouncer d = new Debouncer(3);
        assertFalse(d.update(true));
        assertFalse(d.update(true));
        assertTrue(d.update(true));
        assertTrue(d.state());
    }

    @Test
    void singleNoisyFrameResetsStreak() {
        Debouncer d = new Debouncer(3);
        d.update(true);
        d.update(true);
        d.update(false); // glitch
        assertFalse(d.update(true));
        assertFalse(d.state());
    }

    @Test
    void flipsBackAfterCatLeaves() {
        Debouncer d = new Debouncer(2);
        d.update(true);
        d.update(true);
        assertFalse(d.update(false));
        assertTrue(d.update(false));
        assertFalse(d.state());
    }
}
