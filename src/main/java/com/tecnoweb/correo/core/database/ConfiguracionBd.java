package com.tecnoweb.correo.core.database;

import java.util.function.Function;

public record ConfiguracionBd(
        String host,
        String puerto,
        String baseDatos,
        String usuario,
        String contrasenia) {

    public static ConfiguracionBd desde(Function<String, String> entorno) {
        return new ConfiguracionBd(
                valor(entorno, "DB_HOST", "localhost"),
                valor(entorno, "DB_PORT", "5432"),
                valor(entorno, "DB_DATABASE", "postgres"),
                valor(entorno, "DB_USER", "postgres"),
                valor(entorno, "DB_PASS", ""));
    }

    public String url() {
        return "jdbc:postgresql://" + host + ":" + puerto + "/" + baseDatos;
    }

    private static String valor(Function<String, String> entorno, String clave, String porDefecto) {
        String valor = entorno.apply(clave);
        return valor == null ? porDefecto : valor;
    }
}
