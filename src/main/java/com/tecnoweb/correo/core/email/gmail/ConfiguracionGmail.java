package com.tecnoweb.correo.core.email.gmail;

import java.util.function.Function;

public record ConfiguracionGmail(
        String correo,
        String clientId,
        String clientSecret,
        String refreshToken,
        String urlToken,
        String servidorImap,
        int puertoImap,
        String servidorSmtp,
        int puertoSmtp) {
    private static final String URL_TOKEN_POR_DEFECTO = "https://oauth2.googleapis.com/token";
    private static final String SERVIDOR_IMAP = "imap.gmail.com";
    private static final int PUERTO_IMAP = 993;
    private static final String SERVIDOR_SMTP = "smtp.gmail.com";
    private static final int PUERTO_SMTP = 587;

    public static ConfiguracionGmail desde(Function<String, String> entorno) {
        String urlToken = entorno.apply("GMAIL_TOKEN_URL");
        return new ConfiguracionGmail(
                entorno.apply("GMAIL_ADDRESS"),
                entorno.apply("GMAIL_CLIENT_ID"),
                entorno.apply("GMAIL_CLIENT_SECRET"),
                entorno.apply("GMAIL_REFRESH_TOKEN"),
                urlToken == null || urlToken.isBlank() ? URL_TOKEN_POR_DEFECTO : urlToken,
                SERVIDOR_IMAP, PUERTO_IMAP, SERVIDOR_SMTP, PUERTO_SMTP);
    }
}
