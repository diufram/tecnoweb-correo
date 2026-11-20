package com.tecnoweb.correo.shared.infra.logging;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;

/**
 * Appends log lines to a file and keeps it bounded: when it reaches the size limit it is moved
 * to {@code <name>.1}, replacing the previous backup.
 */
final class FileLogWriter {

    static final long DEFAULT_MAX_BYTES = 5L * 1024 * 1024;

    private final Path file;
    private final long maxBytes;
    private boolean failureReported;

    FileLogWriter(Path file) {
        this(file, DEFAULT_MAX_BYTES);
    }

    FileLogWriter(Path file, long maxBytes) {
        this.file = file;
        this.maxBytes = maxBytes;
    }

    synchronized void write(String entry) {
        try {
            Files.createDirectories(file.toAbsolutePath().getParent());
            rotateIfNeeded();
            Files.writeString(
                    file,
                    entry + System.lineSeparator(),
                    StandardCharsets.UTF_8,
                    StandardOpenOption.CREATE,
                    StandardOpenOption.APPEND);
        } catch (IOException ex) {
            reportFailureOnce(ex);
        }
    }

    private void rotateIfNeeded() throws IOException {
        if (Files.exists(file) && Files.size(file) >= maxBytes) {
            Files.move(file, file.resolveSibling(file.getFileName() + ".1"), StandardCopyOption.REPLACE_EXISTING);
        }
    }

    private void reportFailureOnce(IOException ex) {
        if (!failureReported) {
            failureReported = true;
            System.err.println("Could not write log file " + file + ": " + ex.getMessage());
        }
    }
}
