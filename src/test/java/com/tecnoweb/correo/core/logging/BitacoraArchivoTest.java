package com.tecnoweb.correo.core.logging;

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

class BitacoraArchivoTest {

    @TempDir
    Path logDir;

    @BeforeEach
    void enableFileLogging() {
        Bitacora.configurarLogEnArchivo(logDir);
    }

    @AfterEach
    void disableFileLogging() {
        Bitacora.configurarLogEnArchivo(null);
    }

    @Test
    void splitsErrorsAndAccessEntriesIntoSeparateFiles() throws IOException {
        Bitacora.informar("ANALYZER", "Executed command LIST_TICKET for ana@uagrm.edu.bo");
        Bitacora.exito("POP3", "Mail processed");
        Bitacora.advertir("ANALYZER", "Unauthorized sender rejected: x@y.com");
        Bitacora.error("ANALYZER", "Unexpected error running INSERT_FAQ");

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
        Bitacora.error("POP3", "Failed to process message: boom", new IllegalStateException("boom"));

        String error = Files.readString(logDir.resolve("error.log"));

        assertTrue(error.contains("java.lang.IllegalStateException: boom"));
        assertTrue(error.contains("at com.tecnoweb.correo.core.logging.BitacoraArchivoTest"));
    }

    @Test
    void lineBreaksInMessagesCannotForgeLogEntries() throws IOException {
        Bitacora.advertir("ANALYZER", "Syntax error: bad\n2026-01-01 [INFO] FAKE - injected");

        String error = Files.readString(logDir.resolve("access.log"));

        assertEquals(1, error.lines().count());
    }

    @Test
    void doesNotCreateFilesWhenFileLoggingIsDisabled() {
        Bitacora.configurarLogEnArchivo(null);

        Bitacora.informar("SYSTEM", "console only");

        assertFalse(Files.exists(logDir.resolve("access.log")));
        assertFalse(Files.exists(logDir.resolve("error.log")));
    }
}
