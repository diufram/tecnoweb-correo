package com.tecnoweb.correo.core.email.gmail;

import java.util.Locale;
import java.util.function.Function;

public record ConfiguracionGmail(
        String correo,
        String contrasenia,
        String servidorImap,
        int puertoImap,
        String servidorSmtp,
        int puertoSmtp,
        boolean soloNuevos) {
    private static final String SERVIDOR_IMAP = "imap.gmail.com";
    private static final int PUERTO_IMAP = 993;
    private static final String SERVIDOR_SMTP = "smtp.gmail.com";
    private static final int PUERTO_SMTP = 587;
    private static final String VARIABLE_SOLO_NUEVOS = "GMAIL_SOLO_NUEVOS";

    public static ConfiguracionGmail desde(Function<String, String> entorno) {
        return new ConfiguracionGmail(
                exigir(entorno, "GMAIL_ADDRESS"),
                exigir(entorno, "GMAIL_APP_PASSWORD").replaceAll("\\s", ""),
                SERVIDOR_IMAP, PUERTO_IMAP, SERVIDOR_SMTP, PUERTO_SMTP,
                soloNuevos(entorno));
    }

    private static String exigir(Function<String, String> entorno, String variable) {
        String valor = entorno.apply(variable);
        if (valor == null || valor.isBlank()) {
            throw new IllegalArgumentException("Falta definir " + variable);
        }
        return valor.trim();
    }

    /** Opcional: por defecto true, es decir, solo se procesan los correos recibidos después de arrancar. */
    private static boolean soloNuevos(Function<String, String> entorno) {
        String valor = entorno.apply(VARIABLE_SOLO_NUEVOS);
        if (valor == null || valor.isBlank()) {
            return true;
        }
        return switch (valor.trim().toLowerCase(Locale.ROOT)) {
            case "true" -> true;
            case "false" -> false;
            default -> throw new IllegalArgumentException(VARIABLE_SOLO_NUEVOS + " debe ser true o false y vale '"
                    + valor + "'");
        };
    }
}
