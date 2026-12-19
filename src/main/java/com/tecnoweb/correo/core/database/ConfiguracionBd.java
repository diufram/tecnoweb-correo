package com.tecnoweb.correo.core.database;

import java.util.function.Function;

public record ConfiguracionBd(
        String host,
        String puerto,
        String baseDatos,
        String usuario,
        String contrasenia,
        boolean mostrarSql,
        boolean formatearSql,
        int maxIntentosConexion,
        long esperaInicialMs) {
    private static final int INTENTOS_POR_DEFECTO = 5;
    private static final long ESPERA_INICIAL_POR_DEFECTO_MS = 1_000L;

    public static ConfiguracionBd desde(Function<String, String> entorno) {
        return new ConfiguracionBd(
                valor(entorno, "DB_HOST", "localhost"),
                valor(entorno, "DB_PORT", "5432"),
                valor(entorno, "DB_DATABASE", "postgres"),
                valor(entorno, "DB_USER", "postgres"),
                valor(entorno, "DB_PASS", ""),
                leerBooleano(valor(entorno, "HIBERNATE_SHOW_SQL", "false")),
                leerBooleano(valor(entorno, "HIBERNATE_FORMAT_SQL", "false")),
                Integer.parseInt(valor(entorno, "DB_CONNECT_ATTEMPTS", String.valueOf(INTENTOS_POR_DEFECTO))),
                Long.parseLong(valor(entorno, "DB_CONNECT_WAIT_MS", String.valueOf(ESPERA_INICIAL_POR_DEFECTO_MS))));
    }

    public String url() {
        return "jdbc:postgresql://" + host + ":" + puerto + "/" + baseDatos;
    }

    private static String valor(Function<String, String> entorno, String clave, String porDefecto) {
        String valor = entorno.apply(clave);
        return valor == null ? porDefecto : valor;
    }

    private static boolean leerBooleano(String valor) {
        return "true".equalsIgnoreCase(valor) || "1".equals(valor) || "yes".equalsIgnoreCase(valor);
    }
}
