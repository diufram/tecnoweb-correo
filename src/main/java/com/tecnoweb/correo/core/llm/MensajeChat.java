package com.tecnoweb.correo.core.llm;

public record MensajeChat(String rol, String contenido) {
    private static final String ROL_USUARIO = "user";
    private static final String ROL_ASISTENTE = "assistant";

    public static MensajeChat deUsuario(String contenido) {
        return new MensajeChat(ROL_USUARIO, contenido);
    }

    public static MensajeChat deAsistente(String contenido) {
        return new MensajeChat(ROL_ASISTENTE, contenido);
    }
}
