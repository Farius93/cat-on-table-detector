package com.catdetector.camera;

import com.catdetector.logic.TableRegion;
import org.opencv.core.Mat;
import org.opencv.core.Point;
import org.opencv.core.Scalar;
import org.opencv.imgproc.Imgproc;

import java.util.Locale;

/**
 * Draws calibration aids onto a frame: a grid every 0.1 of the image size (so the table area can be read off as
 * fractions directly) and, optionally, the configured table rectangle.
 */
public final class CalibrationOverlay {

    // OpenCV colors are BGR
    private static final Scalar GRID = new Scalar(255, 255, 0);
    private static final Scalar TABLE = new Scalar(0, 255, 0);
    private static final Scalar SHADOW = new Scalar(0, 0, 0);
    private static final int FONT = Imgproc.FONT_HERSHEY_SIMPLEX;

    private CalibrationOverlay() {
    }

    public static void drawGrid(Mat frame) {
        int w = frame.width();
        int h = frame.height();
        for (int i = 1; i < 10; i++) {
            double f = i / 10.0;
            int x = (int) Math.round(f * w);
            int y = (int) Math.round(f * h);
            Imgproc.line(frame, new Point(x, 0), new Point(x, h), GRID, 1);
            Imgproc.line(frame, new Point(0, y), new Point(w, y), GRID, 1);
            String label = String.format(Locale.ROOT, "%.1f", f);
            text(frame, label, new Point(x + 3, 18), GRID, 0.5);
            text(frame, label, new Point(3, y - 4), GRID, 0.5);
        }
    }

    public static void drawTable(Mat frame, TableRegion table) {
        int w = frame.width();
        int h = frame.height();
        Point topLeft = new Point(table.x() * w, table.y() * h);
        Point bottomRight = new Point((table.x() + table.width()) * w, (table.y() + table.height()) * h);
        Imgproc.rectangle(frame, topLeft, bottomRight, TABLE, 3);
        String label = String.format(Locale.ROOT, "table %.2f,%.2f,%.2f,%.2f",
                table.x(), table.y(), table.width(), table.height());
        double labelY = topLeft.y > 30 ? topLeft.y - 8 : bottomRight.y + 22;
        text(frame, label, new Point(topLeft.x, labelY), TABLE, 0.6);
    }

    /** Text with a dark outline so it stays readable on bright and dark backgrounds. */
    private static void text(Mat frame, String text, Point at, Scalar color, double scale) {
        Imgproc.putText(frame, text, at, FONT, scale, SHADOW, 3, Imgproc.LINE_AA);
        Imgproc.putText(frame, text, at, FONT, scale, color, 1, Imgproc.LINE_AA);
    }
}
