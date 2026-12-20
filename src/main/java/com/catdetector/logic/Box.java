package com.catdetector.logic;

/**
 * Axis-aligned box in normalized image coordinates (0..1, origin top-left).
 */
public record Box(double x, double y, double width, double height) {

    public Box {
        if (width < 0 || height < 0) {
            throw new IllegalArgumentException("width and height must be >= 0");
        }
    }

    public double bottomCenterX() {
        return x + width / 2.0;
    }

    public double bottomY() {
        return y + height;
    }
}
