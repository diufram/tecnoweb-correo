package com.tecnoweb.correo.core.email;

public interface EnviadorDeCorreo {
    ResultadoEnvio enviar(String destinatario, String asunto, String cuerpoHtml);

    /**
     * Envía el correo como respuesta al mensaje {@code enRespuestaA} (su Message-ID), para que el cliente de correo
     * lo muestre en el mismo hilo. Si es nulo, equivale a {@link #enviar(String, String, String)}.
     */
    default ResultadoEnvio enviar(String destinatario, String asunto, String cuerpoHtml, String enRespuestaA) {
        return enviar(destinatario, asunto, cuerpoHtml);
    }

    /** Envía un correo completo, con su Message-ID y sus archivos adjuntos si los lleva. */
    default ResultadoEnvio enviar(CorreoSaliente correo) {
        return enviar(correo.destinatario(), correo.asunto(), correo.cuerpoHtml(), correo.enRespuestaA());
    }
}
