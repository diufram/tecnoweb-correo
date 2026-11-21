package com.tecnoweb.correo.core.validacion;

/** Una regla de negocio no se cumple. Los servicios la lanzan y el mensaje es el que ve el usuario. */
public class ReglaNegocioError extends RuntimeException {

    public ReglaNegocioError(String mensaje) {
        super(mensaje);
    }
}
