package com.tecnoweb.correo.core.email;

import java.util.List;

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
