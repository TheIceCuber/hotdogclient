package dev.hotdog;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/** Appends to config/hotdogclient/runs.log as things happen, so a crash loses nothing. */
public final class RunLog {
    private boolean active;

    public static Path file() {
        return Config.folder().resolve("runs.log");
    }

    public void start() {
        active = true;
        append("\n=== Blood opened " + LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")) + " ===");
    }

    public void add(int ticks, long nanos, String what) {
        if (active) append("[tick " + ticks + " | real " + dev.hotdog.core.Format.nanos(nanos) + "] " + what);
    }

    public void stop() {
        active = false;
    }

    /** Records your own verdict under the latest run. */
    public boolean mark(String verdict) {
        if (!Files.exists(file())) return false;
        append("Marked by you: " + verdict);
        return true;
    }

    private static void append(String line) {
        try {
            Files.createDirectories(Config.folder());
            Files.writeString(file(), line + "\n", StandardOpenOption.CREATE, StandardOpenOption.APPEND);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}
