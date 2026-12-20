package com.tecnoweb.correo.core.errores;

/** Un registro que se pidió no existe (E07). */
public class ErrorNoEncontrado extends ErrorAplicacion {
    public ErrorNoEncontrado(String mensajeUsuario) {
        super(CodigoError.E07, mensajeUsuario);
    }
}
