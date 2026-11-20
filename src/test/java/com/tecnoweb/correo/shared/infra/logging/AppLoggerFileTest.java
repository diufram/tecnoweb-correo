package com.tecnoweb.correo.shared.infra.logging;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class AppLoggerFileTest {

    @TempDir
    Path logDir;

    @BeforeEach
    void enableFileLogging() {
        AppLogger.configureFileLogging(logDir);
    }

    @AfterEach
    void disableFileLogging() {
        AppLogger.configureFileLogging(null);
    }

    @Test
    void splitsErrorsAndAccessEntriesIntoSeparateFiles() throws IOException {
        AppLogger.info("ANALYZER", "Executed command LIST_TICKET for ana@uagrm.edu.bo");
        AppLogger.success("POP3", "Mail processed");
        AppLogger.warning("ANALYZER", "Unauthorized sender rejected: x@y.com");
        AppLogger.error("ANALYZER", "Unexpected error running INSERT_FAQ");

        String access = Files.readString(logDir.resolve("access.log"));
        String error = Files.readString(logDir.resolve("error.log"));

        assertTrue(access.contains("[INFO] ANALYZER - Executed command LIST_TICKET for ana@uagrm.edu.bo"));
        assertTrue(access.contains("[SUCCESS] POP3 - Mail processed"));
        assertTrue(access.contains("[WARNING] ANALYZER - Unauthorized sender rejected: x@y.com"));
        assertEquals(3, access.lines().count());
        assertTrue(error.contains("[ERROR] ANALYZER - Unexpected error running INSERT_FAQ"));
        assertEquals(1, error.lines().count());
    }

    @Test
    void errorWithCauseWritesTheStackTrace() throws IOException {
        AppLogger.error("POP3", "Failed to process message: boom", new IllegalStateException("boom"));

        String error = Files.readString(logDir.resolve("error.log"));

        assertTrue(error.contains("java.lang.IllegalStateException: boom"));
        assertTrue(error.contains("at com.tecnoweb.correo.shared.infra.logging.AppLoggerFileTest"));
    }

    @Test
    void lineBreaksInMessagesCannotForgeLogEntries() throws IOException {
        AppLogger.warning("ANALYZER", "Syntax error: bad\n2026-01-01 [INFO] FAKE - injected");

        String error = Files.readString(logDir.resolve("access.log"));

        assertEquals(1, error.lines().count());
    }

    @Test
    void doesNotCreateFilesWhenFileLoggingIsDisabled() {
        AppLogger.configureFileLogging(null);

        AppLogger.info("SYSTEM", "console only");

        assertFalse(Files.exists(logDir.resolve("access.log")));
        assertFalse(Files.exists(logDir.resolve("error.log")));
    }
}
