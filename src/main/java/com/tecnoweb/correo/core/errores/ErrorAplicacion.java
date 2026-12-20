package com.tecnoweb.correo.core.errores;

public class ErrorAplicacion extends RuntimeException {
    private final CodigoError codigo;

    /** Regla de negocio incumplida (E08). */
    public ErrorAplicacion(String mensajeUsuario) {
        this(CodigoError.E08, mensajeUsuario);
    }

    public ErrorAplicacion(String mensajeUsuario, Throwable causa) {
        super(mensajeUsuario, causa);
        this.codigo = CodigoError.E08;
    }

    public ErrorAplicacion(CodigoError codigo, String mensajeUsuario) {
        super(mensajeUsuario);
        this.codigo = codigo;
    }

    public CodigoError getCodigo() {
        return codigo;
    }
}
