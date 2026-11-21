package com.tecnoweb.correo.core.email;

import java.util.Arrays;

/**
 * Immutable representation of an email attachment extracted from an incoming MIME message.
 */
public record AdjuntoEntrante(
        String nombreOriginal,
        String extension,
        String tipoContenido,
        byte[] contenido
) {
    public AdjuntoEntrante {
        contenido = contenido == null ? new byte[0] : Arrays.copyOf(contenido, contenido.length);
    }

    @Override
    public byte[] contenido() {
        return Arrays.copyOf(contenido, contenido.length);
    }
}
