package com.catdetector;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * Timestamped log: events go to the console and are appended to a file; debug lines go to the console only,
 * so the file stays small enough to read through.
 */
final class EventLog {

    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private final Path file;

    EventLog(Path file) {
        this.file = file;
    }

    void event(String format, Object... args) {
        String line = line(format, args);
        System.out.println(line);
        try {
            Files.writeString(file, line + System.lineSeparator(), StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (IOException e) {
            throw new UncheckedIOException("Could not write to log file " + file.toAbsolutePath(), e);
        }
    }

    void debug(String format, Object... args) {
        System.out.println(line(format, args));
    }

    private static String line(String format, Object... args) {
        return "[" + LocalDateTime.now().format(TIME) + "] " + format.formatted(args);
    }
}
