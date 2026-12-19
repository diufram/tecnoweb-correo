package com.tecnoweb.correo.core.logging;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class LoggerTest {
    @TempDir
    Path directorio;

    @Test
    void cadaDestinoRecibeSoloLosNivelesQueAcepta() throws IOException {
        Logger logger = loggerConArchivos("ANALIZADOR");

        logger.informar("Comando ejecutado");
        logger.exito("Correo procesado");
        logger.advertir("Remitente rechazado");
        logger.error("Fallo inesperado");

        String acceso = Files.readString(directorio.resolve("access.log"));
        String errores = Files.readString(directorio.resolve("error.log"));
        assertTrue(acceso.contains("[INFO] ANALIZADOR - Comando ejecutado"));
        assertTrue(acceso.contains("[SUCCESS] ANALIZADOR - Correo procesado"));
        assertTrue(acceso.contains("[WARNING] ANALIZADOR - Remitente rechazado"));
        assertEquals(3, acceso.lines().count());
        assertTrue(errores.contains("[ERROR] ANALIZADOR - Fallo inesperado"));
        assertEquals(1, errores.lines().count());
    }

    @Test
    void unErrorConCausaEscribeLaTrazaEnArchivoYConsola() throws IOException {
        ByteArrayOutputStream consola = new ByteArrayOutputStream();
        Logger logger = new Logger("BD", List.of(
                new DestinoConsola(new PrintStream(consola, true, StandardCharsets.UTF_8), false),
                new DestinoArchivo(directorio.resolve("error.log"), nivel -> nivel == NivelLog.ERROR)));

        logger.error("No se pudo guardar", new IllegalStateException("boom"));

        assertTrue(Files.readString(directorio.resolve("error.log")).contains("java.lang.IllegalStateException: boom"));
        assertTrue(consola.toString(StandardCharsets.UTF_8).contains("java.lang.IllegalStateException: boom"));
    }

    @Test
    void losSaltosDeLineaNoPermitenFalsificarEntradas() throws IOException {
        Logger logger = loggerConArchivos("BD");

        logger.error("primera\n2026-01-01 [INFO] FALSO - inyectado");

        assertEquals(1, Files.readString(directorio.resolve("error.log")).lines().count());
    }

    @Test
    void elLoggerDerivadoConservaLosDestinosYCambiaElOrigen() throws IOException {
        Logger logger = loggerConArchivos("SYSTEM").paraOrigen("DATABASE");

        logger.error("Conexión perdida");

        assertTrue(Files.readString(directorio.resolve("error.log")).contains("[ERROR] DATABASE - Conexión perdida"));
    }

    @Test
    void laConsolaSinColoresUsaUnFormatoPlano() {
        ByteArrayOutputStream consola = new ByteArrayOutputStream();
        Logger logger = new Logger("POP3", List.of(
                new DestinoConsola(new PrintStream(consola, true, StandardCharsets.UTF_8), false)));

        logger.advertir("Sin correos");

        assertEquals("[WARNING] POP3 - Sin correos", consola.toString(StandardCharsets.UTF_8).trim());
    }

    @Test
    void noCreaArchivosParaNivelesQueNingunDestinoAcepta() {
        Logger logger = loggerConArchivos("BD");

        logger.informar("solo informa");

        assertFalse(Files.exists(directorio.resolve("error.log")));
    }

    @Test
    void rotaElArchivoAUnRespaldoAlLlegarAlLimite() throws IOException {
        DestinoArchivo destino = new DestinoArchivo(directorio.resolve("access.log"), nivel -> true, 20);

        destino.escribir(NivelLog.INFO, "BD", "una línea más larga que veinte bytes", null);
        destino.escribir(NivelLog.INFO, "BD", "nueva", null);

        assertTrue(Files.readString(directorio.resolve("access.log.1")).contains("más larga que veinte bytes"));
        assertTrue(Files.readString(directorio.resolve("access.log")).contains("nueva"));
    }

    private Logger loggerConArchivos(String origen) {
        return new Logger(origen, List.of(
                new DestinoArchivo(directorio.resolve("access.log"), nivel -> nivel != NivelLog.ERROR),
                new DestinoArchivo(directorio.resolve("error.log"), nivel -> nivel == NivelLog.ERROR)));
    }
}
