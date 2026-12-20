package com.catdetector.logic;

/**
 * The part of the camera image where the table top is, in normalized coordinates (0..1).
 * The camera is fixed, so this is configured once.
 */
public record TableRegion(double x, double y, double width, double height) {

    public TableRegion {
        if (x < 0 || y < 0 || width <= 0 || height <= 0 || x + width > 1.0001 || y + height > 1.0001) {
            throw new IllegalArgumentException("Table region must lie within 0..1: " + x + "," + y + "," + width + "," + height);
        }
    }

    /** Parses "x,y,width,height", e.g. "0.1,0.5,0.8,0.4". */
    public static TableRegion parse(String value) {
        String[] parts = value.split(",");
        if (parts.length != 4) {
            throw new IllegalArgumentException("Expected x,y,width,height but got: " + value);
        }
        return new TableRegion(
                Double.parseDouble(parts[0].trim()),
                Double.parseDouble(parts[1].trim()),
                Double.parseDouble(parts[2].trim()),
                Double.parseDouble(parts[3].trim()));
    }

    public static TableRegion wholeImage() {
        return new TableRegion(0, 0, 1, 1);
    }

    /**
     * A cat counts as "on the table" when the bottom-center of its box (roughly where its paws are)
     * falls inside the table region. This copes better with a cat that sticks up above the table edge
     * than a plain overlap test does.
     */
    public boolean contains(Box cat) {
        double px = cat.bottomCenterX();
        double py = cat.bottomY();
        return px >= x && px <= x + width && py >= y && py <= y + height;
    }
}
