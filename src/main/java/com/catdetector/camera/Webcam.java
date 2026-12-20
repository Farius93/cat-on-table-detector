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
    private final int deviceIndex;
    private boolean receivedFrame;

    /**
     * @param deviceIndex 0 is usually the first camera; try 1, 2... if your laptop has a built-in one
     */
    public Webcam(int deviceIndex, int width, int height) {
        this.deviceIndex = deviceIndex;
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
            if (!receivedFrame) {
                // The camera opened but never delivered a frame. On Windows this is what happens when another
                // app holds the camera: Media Foundation then logs "can't grab frame. Error: -1072875772"
                // (0xC00D3704, MF_E_HW_MFT_FAILED_START_STREAMING) to native stderr, which Java can't read.
                throw new IllegalStateException(("Camera %d opened but returned no frames. It is probably in use"
                        + " by another app (video call, camera app, virtual camera software) - close it and try"
                        + " again. Also check the OS camera privacy settings.").formatted(deviceIndex));
            }
            throw new IllegalStateException("Camera %d stopped returning frames (disconnected, or taken over by another app?)"
                    .formatted(deviceIndex));
        }
        receivedFrame = true;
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
