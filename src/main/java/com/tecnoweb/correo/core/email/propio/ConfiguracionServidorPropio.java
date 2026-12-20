package com.tecnoweb.correo.core.email.propio;

import java.util.function.Function;

public record ConfiguracionServidorPropio(
        String servidor,
        String correo,
        String usuario,
        String contrasenia,
        int puertoPop3,
        int puertoSmtp) {
    public static ConfiguracionServidorPropio desde(Function<String, String> entorno) {
        return new ConfiguracionServidorPropio(
                exigir(entorno, "MAIL_HOST"),
                exigir(entorno, "MAIL_EMAIL"),
                exigir(entorno, "MAIL_USER"),
                exigir(entorno, "MAIL_PASS"),
                puerto(entorno, "MAIL_PORT_POP3"),
                puerto(entorno, "MAIL_PORT_SMTP"));
    }

    private static String exigir(Function<String, String> entorno, String variable) {
        String valor = entorno.apply(variable);
        if (valor == null || valor.isBlank()) {
            throw new IllegalArgumentException("Falta definir " + variable);
        }
        return valor.trim();
    }

    private static int puerto(Function<String, String> entorno, String variable) {
        String valor = exigir(entorno, variable);
        try {
            return Integer.parseInt(valor);
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException(variable + " debe ser un número de puerto y vale '" + valor + "'");
        }
    }
}
