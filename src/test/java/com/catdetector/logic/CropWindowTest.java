package com.catdetector.logic;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CropWindowTest {

    private static final int W = 1280;
    private static final int H = 720;

    @Test
    void smallTableGetsSquareWindowWithMargin() {
        // 410x122 px table -> 573x573 px window centered on it
        CropWindow window = CropWindow.around(TableRegion.parse("0.16,0.35,0.32,0.17"), W, H);

        assertEquals(573, window.width());
        assertEquals(573, window.height());
        assertEquals(123, window.x());
        assertEquals(27, window.y());
    }

    @Test
    void windowIsShiftedToStayInsideFrame() {
        CropWindow window = CropWindow.around(TableRegion.parse("0.0,0.8,0.2,0.2"), W, H);

        assertEquals(0, window.x());
        assertEquals(H - window.height(), window.y());
        assertTrue(window.x() + window.width() <= W);
    }

    @Test
    void largeTableUsesWholeFrame() {
        assertTrue(CropWindow.around(TableRegion.wholeImage(), W, H).isWhole(W, H));
        assertTrue(CropWindow.around(TableRegion.parse("0.1,0.1,0.8,0.8"), W, H).isWhole(W, H));
    }

    @Test
    void mapsBoxBackToFrameCoordinates() {
        CropWindow window = new CropWindow(100, 50, 400, 200);

        Box box = window.toFrame(new Box(0.5, 0.5, 0.25, 0.5), W, H);

        assertEquals(300.0 / W, box.x(), 1e-9);
        assertEquals(150.0 / H, box.y(), 1e-9);
        assertEquals(100.0 / W, box.width(), 1e-9);
        assertEquals(100.0 / H, box.height(), 1e-9);
    }
}
