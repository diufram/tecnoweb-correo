package com.tecnoweb.correo.core.comandos;

import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;

/** Cómo se escriben los datos más comunes en las respuestas. */
public final class FormatoRespuesta {
    private static final DateTimeFormatter FECHA = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private FormatoRespuesta() {
    }

    public static String siNo(boolean valor) {
        return valor ? "Sí" : "No";
    }

    public static String fecha(OffsetDateTime fecha) {
        return fecha == null ? "—" : fecha.format(FECHA);
    }

    public static String vacioSiNulo(String texto) {
        return texto == null ? "" : texto;
    }

    /** Recorta un texto largo para las tablas, donde cada celda debe ser corta. */
    public static String recortar(String texto, int maximo) {
        if (texto == null) {
            return "";
        }
        return texto.length() <= maximo ? texto : texto.substring(0, maximo) + "…";
    }
}
