package com.tecnoweb.correo.core.adjuntos;

/**
 * Un archivo que venía en un correo. Si superaba el tamaño máximo no se leyó y {@code contenido} es nulo, para poder
 * avisar al usuario sin tener el archivo entero en memoria.
 */
public record AdjuntoRecibido(String nombre, long tamano, byte[] contenido) {
    public boolean excedeElTamanoMaximo() {
        return contenido == null;
    }
}
