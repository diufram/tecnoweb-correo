package com.tecnoweb.correo.core.validacion;

/** Un campo del comando falta o no tiene el tipo correcto. El mensaje es el que ve el usuario. */
public class ErrorValidacion extends RuntimeException {

    public ErrorValidacion(String mensaje) {
        super(mensaje);
    }
}
