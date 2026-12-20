package com.tecnoweb.correo.modules.interaccion;

/** Una pregunta y su respuesta de la base de conocimiento, con lo bien que coincide con la consulta (0 si no hay). */
public record EntradaDeConocimiento(Long id, String pregunta, String respuesta, int puntaje) {
}
