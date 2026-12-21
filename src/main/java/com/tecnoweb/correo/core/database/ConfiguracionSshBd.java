package com.tecnoweb.correo.core.database;

import java.util.function.Function;

public record ConfiguracionSshBd(
        boolean habilitado,
        String host,
        int puerto,
        String usuario,
        String contrasenia,
        int timeoutSegundos) {

    private static final int PUERTO_POR_DEFECTO = 22;
    private static final int TIMEOUT_POR_DEFECTO_SEGUNDOS = 15;

    public static ConfiguracionSshBd desde(Function<String, String> entorno) {
        boolean habilitado = Boolean.parseBoolean(texto(entorno, "DB_SSH_ENABLED", "false"));
        if (!habilitado) {
            return new ConfiguracionSshBd(false, "", PUERTO_POR_DEFECTO, "", "", TIMEOUT_POR_DEFECTO_SEGUNDOS);
        }
        String host = texto(entorno, "DB_SSH_HOST", "");
        if (host.isEmpty()) {
            throw new IllegalArgumentException("DB_SSH_HOST es obligatorio cuando DB_SSH_ENABLED=true.");
        }
        String usuario = texto(entorno, "DB_SSH_USER", "");
        if (usuario.isEmpty()) {
            throw new IllegalArgumentException("DB_SSH_USER es obligatorio cuando DB_SSH_ENABLED=true.");
        }
        int puerto = entero(entorno, "DB_SSH_PORT", PUERTO_POR_DEFECTO, 1, 65535);
        int timeout = entero(entorno, "DB_SSH_TIMEOUT_SEGUNDOS", TIMEOUT_POR_DEFECTO_SEGUNDOS, 1, 300);
        String contrasenia = entorno.apply("DB_SSH_PASS");
        return new ConfiguracionSshBd(true, host, puerto, usuario, contrasenia == null ? "" : contrasenia, timeout);
    }

    public int timeoutMilisegundos() {
        return timeoutSegundos * 1000;
    }

    private static String texto(Function<String, String> entorno, String clave, String porDefecto) {
        String valor = entorno.apply(clave);
        return valor == null || valor.isBlank() ? porDefecto : valor.trim();
    }

    private static int entero(Function<String, String> entorno, String clave, int porDefecto, int minimo, int maximo) {
        String valor = entorno.apply(clave);
        if (valor == null || valor.isBlank()) {
            return porDefecto;
        }
        try {
            int numero = Integer.parseInt(valor.trim());
            if (numero < minimo || numero > maximo) {
                throw new NumberFormatException();
            }
            return numero;
        } catch (NumberFormatException ex) {
            throw new IllegalArgumentException(
                    clave + " debe ser un entero entre " + minimo + " y " + maximo + " y vale '" + valor + "'");
        }
    }
}
