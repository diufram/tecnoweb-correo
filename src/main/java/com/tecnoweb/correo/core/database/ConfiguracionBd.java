package com.tecnoweb.correo.core.database;

import io.github.cdimascio.dotenv.Dotenv;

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

    public static ConfiguracionBd desdeEntorno() {
        Dotenv entorno = Dotenv.configure().ignoreIfMissing().load();
        return new ConfiguracionBd(
                entorno.get("DB_HOST", "localhost"),
                entorno.get("DB_PORT", "5432"),
                entorno.get("DB_DATABASE", "postgres"),
                entorno.get("DB_USER", "postgres"),
                entorno.get("DB_PASS", ""),
                leerBooleano(entorno.get("HIBERNATE_SHOW_SQL", "false")),
                leerBooleano(entorno.get("HIBERNATE_FORMAT_SQL", "false")),
                Integer.parseInt(entorno.get("DB_CONNECT_ATTEMPTS", String.valueOf(INTENTOS_POR_DEFECTO))),
                Long.parseLong(entorno.get("DB_CONNECT_WAIT_MS", String.valueOf(ESPERA_INICIAL_POR_DEFECTO_MS))));
    }

    public String url() {
        return "jdbc:postgresql://" + host + ":" + puerto + "/" + baseDatos;
    }

    private static boolean leerBooleano(String valor) {
        return valor != null && ("true".equalsIgnoreCase(valor) || "1".equals(valor) || "yes".equalsIgnoreCase(valor));
    }
}
