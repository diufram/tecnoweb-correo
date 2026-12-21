package com.tecnoweb.correo.core.email.propio;

import java.util.function.Function;

public record ConfiguracionServidorPropio(
        String servidor,
        String correo,
        String usuario,
        String contrasenia,
        int puertoPop3,
        int puertoSmtp,
        int tiempoEsperaMs) {
    private static final int TIEMPO_ESPERA_POR_DEFECTO_SEGUNDOS = 30;

    public ConfiguracionServidorPropio(String servidor, String correo, String usuario, String contrasenia,
            int puertoPop3, int puertoSmtp) {
        this(servidor, correo, usuario, contrasenia, puertoPop3, puertoSmtp,
                TIEMPO_ESPERA_POR_DEFECTO_SEGUNDOS * 1000);
    }

    public static ConfiguracionServidorPropio desde(Function<String, String> entorno) {
        return new ConfiguracionServidorPropio(
                exigir(entorno, "MAIL_HOST"),
                exigir(entorno, "MAIL_EMAIL"),
                exigir(entorno, "MAIL_USER"),
                exigir(entorno, "MAIL_PASS"),
                puerto(entorno, "MAIL_PORT_POP3"),
                puerto(entorno, "MAIL_PORT_SMTP"),
                tiempoEsperaEnMs(entorno));
    }

    /** Opcional: cuánto espera cada conexión al servidor (POP3 y SMTP) antes de rendirse; por defecto 30 s. */
    private static int tiempoEsperaEnMs(Function<String, String> entorno) {
        String valor = entorno.apply("MAIL_TIMEOUT_SEGUNDOS");
        if (valor == null || valor.isBlank()) {
            return TIEMPO_ESPERA_POR_DEFECTO_SEGUNDOS * 1000;
        }
        try {
            int segundos = Integer.parseInt(valor.trim());
            if (segundos < 1) {
                throw new NumberFormatException();
            }
            return segundos * 1000;
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException("MAIL_TIMEOUT_SEGUNDOS debe ser un entero mayor a 0 y vale '"
                    + valor + "'");
        }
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
