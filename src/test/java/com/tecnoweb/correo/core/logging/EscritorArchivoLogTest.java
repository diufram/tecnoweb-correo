package com.tecnoweb.correo.core.logging;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class EscritorArchivoLogTest {

    @TempDir
    Path logDir;

    @Test
    void createsMissingDirectoriesAndAppendsLines() throws IOException {
        Path file = logDir.resolve("nested").resolve("access.log");
        EscritorArchivoLog writer = new EscritorArchivoLog(file);

        writer.write("first");
        writer.write("second");

        assertEquals(java.util.List.of("first", "second"), Files.readAllLines(file));
    }

    @Test
    void movesTheFileToABackupWhenItReachesTheSizeLimit() throws IOException {
        Path file = logDir.resolve("access.log");
        EscritorArchivoLog writer = new EscritorArchivoLog(file, 20);

        writer.write("a line that is longer than twenty bytes");
        writer.write("new line");

        assertEquals(java.util.List.of("new line"), Files.readAllLines(file));
        assertTrue(Files.readString(logDir.resolve("access.log.1")).contains("longer than twenty bytes"));
    }
}
