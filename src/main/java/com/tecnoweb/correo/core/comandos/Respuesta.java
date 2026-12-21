package com.tecnoweb.correo.core.comandos;

import java.util.List;
import java.util.Map;

public sealed interface Respuesta {
    String titulo();

    record Tabla(String titulo, List<String> encabezados, List<List<String>> filas) implements Respuesta {
    }

    record Detalle(String titulo, Map<String, String> campos) implements Respuesta {
    }

    record Mensaje(String titulo, String subtitulo) implements Respuesta {
    }

    /** Varias respuestas en un mismo correo, por ejemplo la ficha de un registro y una tabla con su historial. */
    record Compuesta(String titulo, List<Respuesta> partes) implements Respuesta {
    }
}
