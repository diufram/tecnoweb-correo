package com.tecnoweb.correo.core.email;

import com.tecnoweb.correo.core.adjuntos.AdjuntoRecibido;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;

public record CorreoRecibido(String idMensaje, String remitente, String asunto, String cuerpo,
        Map<String, String> cabeceras, List<AdjuntoRecibido> adjuntos) {
    public CorreoRecibido {
        adjuntos = adjuntos == null ? List.of() : List.copyOf(adjuntos);
        TreeMap<String, String> copia = new TreeMap<>(String.CASE_INSENSITIVE_ORDER);
        if (cabeceras != null) {
            copia.putAll(cabeceras);
        }
        cabeceras = Collections.unmodifiableMap(copia);
    }

    public CorreoRecibido(String idMensaje, String remitente, String asunto, String cuerpo,
            Map<String, String> cabeceras) {
        this(idMensaje, remitente, asunto, cuerpo, cabeceras, List.of());
    }

    public CorreoRecibido(String idMensaje, String remitente, String asunto, String cuerpo) {
        this(idMensaje, remitente, asunto, cuerpo, Map.of());
    }

    public Optional<String> cabecera(String nombre) {
        return Optional.ofNullable(cabeceras.get(nombre)).map(String::trim).filter(valor -> !valor.isEmpty());
    }

    public String remitenteNormalizado() {
        return remitente == null ? "" : remitente.trim().toLowerCase(Locale.ROOT);
    }
}
