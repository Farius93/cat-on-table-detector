package com.catdetector.logic;

/**
 * The part of the frame that is passed to the detector, in pixels.
 * <p>
 * The model sees a 640x640 input. When the table is only a small part of a 1280x720 frame, a cat on it ends up only
 * a few dozen pixels wide and is missed. Cropping to a window around the table first makes the cat several times
 * larger to the model. The window is made roughly square (so the image isn't stretched much) and has a margin, so a
 * cat standing on the table still fits above the table edge.
 */
public record CropWindow(int x, int y, int width, int height) {

    /** Window size relative to the larger side of the table. */
    static final double MARGIN = 1.4;

    /**
     * @return a window around the table; the whole frame if the table (plus margin) is about as big as the frame
     */
    public static CropWindow around(TableRegion table, int frameWidth, int frameHeight) {
        double tableW = table.width() * frameWidth;
        double tableH = table.height() * frameHeight;
        double side = Math.max(tableW, tableH) * MARGIN;
        int w = (int) Math.min(frameWidth, Math.round(Math.max(tableW * MARGIN, side)));
        int h = (int) Math.min(frameHeight, Math.round(Math.max(tableH * MARGIN, side)));

        double centerX = (table.x() + table.width() / 2) * frameWidth;
        double centerY = (table.y() + table.height() / 2) * frameHeight;
        int x = clamp((int) Math.round(centerX - w / 2.0), frameWidth - w);
        int y = clamp((int) Math.round(centerY - h / 2.0), frameHeight - h);
        return new CropWindow(x, y, w, h);
    }

    public static CropWindow whole(int frameWidth, int frameHeight) {
        return new CropWindow(0, 0, frameWidth, frameHeight);
    }

    public boolean isWhole(int frameWidth, int frameHeight) {
        return x == 0 && y == 0 && width == frameWidth && height == frameHeight;
    }

    /** Converts a box normalized to this window into a box normalized to the whole frame. */
    public Box toFrame(Box inWindow, int frameWidth, int frameHeight) {
        return new Box(
                (x + inWindow.x() * width) / frameWidth,
                (y + inWindow.y() * height) / frameHeight,
                inWindow.width() * width / frameWidth,
                inWindow.height() * height / frameHeight);
    }

    private static int clamp(int value, int max) {
        return Math.max(0, Math.min(max, value));
    }
}
