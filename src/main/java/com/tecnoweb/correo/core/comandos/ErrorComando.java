package com.tecnoweb.correo.core.comandos;

public class ErrorComando extends RuntimeException {
    public ErrorComando(String mensaje) {
        super(mensaje);
    }
}
