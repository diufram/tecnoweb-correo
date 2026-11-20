package com.tecnoweb.correo.shared.infra.llm;

/**
 * One message of a chat sent to the LLM ({@code rol} is {@code user} or {@code assistant}).
 */
public record MensajeChat(String rol, String contenido) {

    public static MensajeChat deUsuario(String contenido) {
        return new MensajeChat("user", contenido);
    }

    public static MensajeChat deAsistente(String contenido) {
        return new MensajeChat("assistant", contenido);
    }
}
