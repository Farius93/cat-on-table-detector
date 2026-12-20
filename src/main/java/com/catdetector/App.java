package com.catdetector;

import com.catdetector.camera.Webcam;
import com.catdetector.detection.CatDetector;
import com.catdetector.logic.Box;
import com.catdetector.logic.Debouncer;
import org.opencv.core.Mat;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

public final class App {

    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final DateTimeFormatter FILE_TIME = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss");

    private App() {
    }

    public static void main(String[] args) throws Exception {
        Config config = Config.parse(args);

        try (Webcam camera = new Webcam(config.cameraIndex(), 1280, 720)) {
            if (config.calibrate()) {
                calibrate(camera);
                return;
            }
            try (CatDetector detector = new CatDetector(config.modelUrl(), config.confidence())) {
                run(config, camera, detector);
            }
        }
    }

    private static void calibrate(Webcam camera) {
        Mat frame = camera.grab();
        Path file = Path.of("calibration.jpg");
        Webcam.save(frame, file);
        System.out.printf("Saved %s (%dx%d). Measure the table area and pass it as --table x,y,w,h "
                + "with values as fractions of the width/height.%n", file.toAbsolutePath(), frame.width(), frame.height());
        frame.release();
    }

    private static void run(Config config, Webcam camera, CatDetector detector) throws Exception {
        Debouncer onTable = new Debouncer(config.requiredFrames());
        Files.createDirectories(config.snapshotDir());
        log("Watching camera %d, table area %s. Ctrl+C to stop.", config.cameraIndex(), config.table());

        while (!Thread.currentThread().isInterrupted()) {
            long start = System.currentTimeMillis();
            Mat frame = camera.grab();
            try {
                List<Box> cats = detector.findCats(frame);
                boolean catOnTable = cats.stream().anyMatch(config.table()::contains);

                if (onTable.update(catOnTable)) {
                    if (onTable.state()) {
                        Path snapshot = config.snapshotDir().resolve("cat-" + LocalDateTime.now().format(FILE_TIME) + ".jpg");
                        Webcam.save(frame, snapshot);
                        log("CAT ON THE TABLE! (saved %s)", snapshot);
                    } else {
                        log("Table is clear again.");
                    }
                }
            } finally {
                frame.release();
            }

            long sleep = config.intervalMs() - (System.currentTimeMillis() - start);
            if (sleep > 0) {
                Thread.sleep(sleep);
            }
        }
    }

    private static void log(String format, Object... args) {
        System.out.println("[" + LocalDateTime.now().format(TIME) + "] " + format.formatted(args));
    }
}
