package com.tecnoweb.correo.core.adjuntos;

import java.nio.file.Path;

/** Un archivo guardado en disco que se adjunta a un correo de respuesta. */
public record ArchivoAdjunto(String nombre, Path ruta) {
}
