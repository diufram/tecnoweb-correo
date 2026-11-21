package com.tecnoweb.correo.core.email;

import java.util.List;

/**
 * Immutable representation of an incoming email parsed from POP3, including
 * RFC 5322 thread headers, body text, and extracted attachments.
 */
public record CorreoEntrante(
        String remitente,
        String nombreRemitente,
        String asunto,
        String idMensaje,
        List<String> idsReferencia,
        String textoCuerpo,
        List<AdjuntoEntrante> adjuntos) {
    public CorreoEntrante {
        idsReferencia = idsReferencia == null ? List.of() : List.copyOf(idsReferencia);
        adjuntos = adjuntos == null ? List.of() : List.copyOf(adjuntos);
    }
}
