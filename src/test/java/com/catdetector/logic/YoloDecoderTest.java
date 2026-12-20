package com.catdetector.logic;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class YoloDecoderTest {

    private static final int CLASSES = 2;
    private static final int ATTRIBUTES = 4 + CLASSES;
    private static final int SIZE = 100;

    /** Builds attribute-major output: one row per candidate {cx, cy, w, h, score0, score1}. */
    private static float[] output(float[]... candidates) {
        int n = candidates.length;
        float[] out = new float[ATTRIBUTES * n];
        for (int i = 0; i < n; i++) {
            for (int a = 0; a < ATTRIBUTES; a++) {
                out[a * n + i] = candidates[i][a];
            }
        }
        return out;
    }

    @Test
    void decodesBoxToNormalizedCoordinates() {
        float[] out = output(new float[]{50, 40, 20, 10, 0.0f, 0.9f});

        List<Detection> found = YoloDecoder.decode(out, ATTRIBUTES, 1, 1, 0.5, SIZE);

        assertEquals(1, found.size());
        assertEquals(0.9, found.get(0).confidence(), 1e-6);
        Box b = found.get(0).box();
        assertEquals(0.40, b.x(), 1e-6);
        assertEquals(0.35, b.y(), 1e-6);
        assertEquals(0.20, b.width(), 1e-6);
        assertEquals(0.10, b.height(), 1e-6);
    }

    @Test
    void ignoresOtherClassesAndLowScores() {
        float[] out = output(
                new float[]{50, 50, 10, 10, 0.95f, 0.1f},  // other class
                new float[]{20, 20, 10, 10, 0.0f, 0.3f});  // our class, too low

        assertTrue(YoloDecoder.decode(out, ATTRIBUTES, 2, 1, 0.5, SIZE).isEmpty());
    }

    @Test
    void suppressesOverlappingBoxesKeepingBestScore() {
        float[] out = output(
                new float[]{50, 50, 20, 20, 0, 0.6f},
                new float[]{51, 50, 20, 20, 0, 0.9f},   // same cat, higher score
                new float[]{10, 10, 10, 10, 0, 0.7f});  // a second cat elsewhere

        List<Detection> found = YoloDecoder.decode(out, ATTRIBUTES, 3, 1, 0.5, SIZE);

        assertEquals(2, found.size());
        assertEquals(0.41, found.get(0).box().x(), 1e-6);
        assertEquals(0.9, found.get(0).confidence(), 1e-6);
        assertEquals(0.05, found.get(1).box().x(), 1e-6);
    }

    @Test
    void clampsBoxesAtImageEdge() {
        float[] out = output(new float[]{5, 95, 20, 20, 0, 0.9f});

        Box b = YoloDecoder.decode(out, ATTRIBUTES, 1, 1, 0.5, SIZE).get(0).box();

        assertEquals(0.0, b.x(), 1e-6);
        assertEquals(1.0, b.bottomY(), 1e-6);
    }

    @Test
    void rejectsMismatchedOutputSize() {
        assertThrows(IllegalArgumentException.class,
                () -> YoloDecoder.decode(new float[5], ATTRIBUTES, 1, 1, 0.5, SIZE));
    }
}
