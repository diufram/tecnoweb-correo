package com.tecnoweb.correo.core.adjuntos;

import java.nio.file.Path;
import java.util.function.Function;

/**
 * Dónde se guardan los adjuntos ({@code PATH_FILE}, opcional hasta que se necesita) y cuánto puede pesar cada uno
 * ({@code ADJUNTOS_MAX_MB}, por defecto 10).
 */
public record ConfiguracionAdjuntos(Path carpeta, long maximoBytes) {
    private static final long MAXIMO_POR_DEFECTO_MB = 10;
    private static final long BYTES_POR_MB = 1024 * 1024;

    public static ConfiguracionAdjuntos desde(Function<String, String> entorno) {
        String carpeta = entorno.apply("PATH_FILE");
        return new ConfiguracionAdjuntos(
                carpeta == null || carpeta.isBlank() ? null : Path.of(carpeta.trim()),
                maximoEnMb(entorno) * BYTES_POR_MB);
    }

    public long maximoEnMb() {
        return maximoBytes / BYTES_POR_MB;
    }

    private static long maximoEnMb(Function<String, String> entorno) {
        String valor = entorno.apply("ADJUNTOS_MAX_MB");
        if (valor == null || valor.isBlank()) {
            return MAXIMO_POR_DEFECTO_MB;
        }
        try {
            long mb = Long.parseLong(valor.trim());
            if (mb < 1) {
                throw new NumberFormatException();
            }
            return mb;
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException("ADJUNTOS_MAX_MB debe ser un entero mayor a 0 y vale '" + valor + "'");
        }
    }
}
