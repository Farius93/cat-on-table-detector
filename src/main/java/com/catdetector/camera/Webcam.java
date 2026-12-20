package com.catdetector.camera;

import nu.pattern.OpenCV;
import org.opencv.core.Mat;
import org.opencv.imgcodecs.Imgcodecs;
import org.opencv.videoio.VideoCapture;
import org.opencv.videoio.Videoio;

import java.nio.file.Path;

/**
 * Grabs frames from a USB webcam with OpenCV.
 */
public final class Webcam implements AutoCloseable {

    static {
        OpenCV.loadLocally();
    }

    private final VideoCapture capture;

    /**
     * @param deviceIndex 0 is usually the first camera; try 1, 2... if your laptop has a built-in one
     */
    public Webcam(int deviceIndex, int width, int height) {
        capture = new VideoCapture(deviceIndex);
        if (!capture.isOpened()) {
            throw new IllegalStateException("Could not open camera " + deviceIndex);
        }
        capture.set(Videoio.CAP_PROP_FRAME_WIDTH, width);
        capture.set(Videoio.CAP_PROP_FRAME_HEIGHT, height);
    }

    /**
     * Returns the latest frame (BGR). The caller owns the Mat and should release() it.
     */
    public Mat grab() {
        // Webcams buffer a few frames; drop stale ones so we see "now", not a second ago.
        for (int i = 0; i < 4; i++) {
            capture.grab();
        }
        Mat frame = new Mat();
        if (!capture.retrieve(frame) || frame.empty()) {
            frame.release();
            throw new IllegalStateException("Camera returned an empty frame");
        }
        return frame;
    }

    public static void save(Mat frame, Path file) {
        Imgcodecs.imwrite(file.toString(), frame);
    }

    @Override
    public void close() {
        capture.release();
    }
}
