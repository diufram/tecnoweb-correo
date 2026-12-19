package com.tecnoweb.correo.core.database;

public class ErrorBaseDatos extends RuntimeException {
    private final TipoErrorBd tipo;

    public ErrorBaseDatos(Throwable causa, TipoErrorBd tipo) {
        super("Falló una operación con la base de datos (" + tipo + ")", causa);
        this.tipo = tipo;
    }

    public TipoErrorBd getTipo() {
        return tipo;
    }
}
