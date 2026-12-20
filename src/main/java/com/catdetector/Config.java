package com.catdetector;

import com.catdetector.detection.CatDetector;
import com.catdetector.logic.TableRegion;

import java.nio.file.Path;

/**
 * Command-line options, e.g.
 * {@code --camera 0 --table 0.1,0.5,0.8,0.45 --interval-ms 1000 --confidence 0.45 --frames 3}
 */
record Config(
        int cameraIndex,
        TableRegion table,
        long intervalMs,
        double confidence,
        int requiredFrames,
        String modelUrl,
        Path snapshotDir,
        Path logFile,
        boolean notifications,
        boolean debug,
        boolean calibrate) {

    static final String USAGE = """
            Options:
              --camera <index>        camera device index (default 0)
              --table x,y,w,h         table area as fractions of the image, 0..1 (default: whole image)
              --interval-ms <ms>      time between checks (default 1000)
              --confidence <0..1>     minimum detection confidence (default 0.45)
              --frames <n>            consecutive frames needed to change state (default 3)
              --model <url>           DJL model URL (default %s)
              --snapshot-dir <dir>    save a picture each time a cat arrives (default: snapshots)
              --log-file <file>       append cat arrived/left events to this file (default: cat-events.log)
              --no-notify             no desktop notification and sound when the cat arrives
              --debug                 print every cat seen in each frame, also off the table
              --calibrate             save one frame with a 0.1 grid (and the --table area, if given) to
                                      calibration.jpg and exit
            """.formatted(CatDetector.DEFAULT_MODEL);

    static Config parse(String[] args) {
        int camera = 0;
        TableRegion table = TableRegion.wholeImage();
        long interval = 1000;
        double confidence = 0.45;
        int frames = 3;
        String model = CatDetector.DEFAULT_MODEL;
        Path snapshots = Path.of("snapshots");
        Path logFile = Path.of("cat-events.log");
        boolean notifications = true;
        boolean debug = false;
        boolean calibrate = false;

        for (int i = 0; i < args.length; i++) {
            String arg = args[i];
            switch (arg) {
                case "--camera" -> camera = Integer.parseInt(value(args, ++i, arg));
                case "--table" -> table = TableRegion.parse(value(args, ++i, arg));
                case "--interval-ms" -> interval = Long.parseLong(value(args, ++i, arg));
                case "--confidence" -> confidence = Double.parseDouble(value(args, ++i, arg));
                case "--frames" -> frames = Integer.parseInt(value(args, ++i, arg));
                case "--model" -> model = value(args, ++i, arg);
                case "--snapshot-dir" -> snapshots = Path.of(value(args, ++i, arg));
                case "--log-file" -> logFile = Path.of(value(args, ++i, arg));
                case "--no-notify" -> notifications = false;
                case "--debug" -> debug = true;
                case "--calibrate" -> calibrate = true;
                case "--help", "-h" -> {
                    System.out.println(USAGE);
                    System.exit(0);
                }
                default -> throw new IllegalArgumentException("Unknown option: " + arg + "\n" + USAGE);
            }
        }
        return new Config(camera, table, interval, confidence, frames, model, snapshots, logFile, notifications, debug, calibrate);
    }

    private static String value(String[] args, int i, String option) {
        if (i >= args.length) {
            throw new IllegalArgumentException("Missing value for " + option);
        }
        return args[i];
    }
}
