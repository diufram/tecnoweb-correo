package com.tecnoweb.correo.core.email.gmail;

import java.util.function.Function;

public record ConfiguracionGmail(
        String correo,
        String contrasenia,
        String servidorImap,
        int puertoImap,
        String servidorSmtp,
        int puertoSmtp) {
    private static final String SERVIDOR_IMAP = "imap.gmail.com";
    private static final int PUERTO_IMAP = 993;
    private static final String SERVIDOR_SMTP = "smtp.gmail.com";
    private static final int PUERTO_SMTP = 587;

    public static ConfiguracionGmail desde(Function<String, String> entorno) {
        return new ConfiguracionGmail(
                exigir(entorno, "GMAIL_ADDRESS"),
                exigir(entorno, "GMAIL_APP_PASSWORD").replaceAll("\\s", ""),
                SERVIDOR_IMAP, PUERTO_IMAP, SERVIDOR_SMTP, PUERTO_SMTP);
    }

    private static String exigir(Function<String, String> entorno, String variable) {
        String valor = entorno.apply(variable);
        if (valor == null || valor.isBlank()) {
            throw new IllegalArgumentException("Falta definir " + variable);
        }
        return valor.trim();
    }
}
