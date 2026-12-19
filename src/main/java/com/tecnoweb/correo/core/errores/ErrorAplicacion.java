package com.tecnoweb.correo.core.errores;

public class ErrorAplicacion extends RuntimeException {
    public ErrorAplicacion(String mensajeUsuario) {
        super(mensajeUsuario);
    }

    public ErrorAplicacion(String mensajeUsuario, Throwable causa) {
        super(mensajeUsuario, causa);
    }
}
