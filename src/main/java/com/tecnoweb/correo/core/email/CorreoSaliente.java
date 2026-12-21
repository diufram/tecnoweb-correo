package com.tecnoweb.correo.core.email;

import com.tecnoweb.correo.core.adjuntos.ArchivoAdjunto;
import java.util.List;

/**
 * Un correo de respuesta listo para enviar. {@code enRespuestaA} es el Message-ID al que contesta (para el hilo),
 * {@code idMensaje} es el Message-ID propio cuando debe ser uno conocido de antemano (el hilo de un ticket), y
 * {@code archivos} son los adjuntos.
 */
public record CorreoSaliente(String destinatario, String asunto, String cuerpoHtml, String enRespuestaA,
        String idMensaje, List<ArchivoAdjunto> archivos) {
    public CorreoSaliente {
        archivos = archivos == null ? List.of() : List.copyOf(archivos);
    }

    public CorreoSaliente(String destinatario, String asunto, String cuerpoHtml, String enRespuestaA) {
        this(destinatario, asunto, cuerpoHtml, enRespuestaA, null, List.of());
    }
}
