package com.catdetector;

import com.catdetector.camera.CalibrationOverlay;
import com.catdetector.camera.Webcam;
import com.catdetector.detection.CatDetector;
import com.catdetector.logic.Box;
import com.catdetector.logic.Debouncer;
import com.catdetector.logic.Detection;
import com.catdetector.logic.TableRegion;
import com.catdetector.notify.Notifier;
import org.opencv.core.Mat;

import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

public final class App {

    private static final DateTimeFormatter FILE_TIME = DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss");

    private App() {
    }

    public static void main(String[] args) throws Exception {
        Config config = Config.parse(args);

        try (Webcam camera = new Webcam(config.cameraIndex(), 1280, 720)) {
            if (config.calibrate()) {
                calibrate(camera, config.table());
                return;
            }
            try (CatDetector detector = new CatDetector(config.modelUrl(), config.confidence(), config.table());
                 Notifier notifier = config.notifications() ? Notifier.create() : null) {
                run(config, camera, detector, notifier);
            }
        }
    }

    private static void calibrate(Webcam camera, TableRegion table) {
        Mat frame = camera.grab();
        CalibrationOverlay.drawGrid(frame);
        boolean tableGiven = !table.equals(TableRegion.wholeImage());
        if (tableGiven) {
            CalibrationOverlay.drawTable(frame, table);
        }
        Path file = Path.of("calibration.jpg");
        Webcam.save(frame, file);
        System.out.printf("Saved %s (%dx%d) with a grid every 0.1 of the image size.%n",
                file.toAbsolutePath(), frame.width(), frame.height());
        if (tableGiven) {
            System.out.println("The green rectangle is the --table area. Adjust it until it covers the table top.");
        } else {
            System.out.println("Read the table top off the grid and pass it as --table x,y,w,h (fractions), then run"
                    + " --calibrate again with that --table to see it drawn in green.");
        }
        frame.release();
    }

    private static void run(Config config, Webcam camera, CatDetector detector, Notifier notifier) throws Exception {
        EventLog log = new EventLog(config.logFile());
        Debouncer onTable = new Debouncer(config.requiredFrames());
        Files.createDirectories(config.snapshotDir());
        log.event("Watching camera %d, table area %s. Ctrl+C to stop.", config.cameraIndex(), config.table());
        System.out.println("Events are also written to " + config.logFile().toAbsolutePath());
        if (notifier == null) {
            System.out.println("Notifications are off (--no-notify).");
        } else if (!notifier.hasDesktopNotifications()) {
            System.out.println("No system tray here, so a cat on the table only plays a sound.");
        }

        while (!Thread.currentThread().isInterrupted()) {
            long start = System.currentTimeMillis();
            Mat frame = camera.grab();
            try {
                List<Detection> cats = detector.findCats(frame);
                boolean catOnTable = cats.stream().map(Detection::box).anyMatch(config.table()::contains);
                if (config.debug()) {
                    log.debug("%s (%d ms)", describe(cats, config.table()), System.currentTimeMillis() - start);
                }

                if (onTable.update(catOnTable)) {
                    if (onTable.state()) {
                        Path snapshot = config.snapshotDir().resolve("cat-" + LocalDateTime.now().format(FILE_TIME) + ".jpg");
                        Webcam.save(frame, snapshot);
                        log.event("CAT ON THE TABLE! (saved %s)", snapshot);
                        if (notifier != null) {
                            notifier.notify("Cat on the table!", "Snapshot saved to " + snapshot);
                        }
                    } else {
                        log.event("Table is clear again.");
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

    /** One debug line per frame, e.g. "1 cat: 87% paws at 0.31,0.52 ON TABLE". */
    private static String describe(List<Detection> cats, TableRegion table) {
        if (cats.isEmpty()) {
            return "no cats";
        }
        return cats.size() + (cats.size() == 1 ? " cat: " : " cats: ") + cats.stream()
                .map(cat -> {
                    Box box = cat.box();
                    return String.format(Locale.ROOT, "%.0f%% paws at %.2f,%.2f %s", cat.confidence() * 100,
                            box.bottomCenterX(), box.bottomY(), table.contains(box) ? "ON TABLE" : "off table");
                })
                .collect(Collectors.joining("; "));
    }
}
