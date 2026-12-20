package com.tecnoweb.correo.core.validacion;

public final class Campo {
    private final Validador validador;
    private final String nombre;
    private final Object valor;

    Campo(Validador validador, String nombre, Object valor) {
        this.validador = validador;
        this.nombre = nombre;
        this.valor = valor;
    }

    public CampoTexto texto() {
        return new CampoTexto(validador, nombre, valor, false);
    }

    public CampoTexto correo() {
        return new CampoTexto(validador, nombre, valor, true);
    }

    public CampoNumero numero() {
        return new CampoNumero(validador, nombre, valor);
    }

    public CampoBooleano booleano() {
        return new CampoBooleano(validador, nombre, valor);
    }

    public CampoFecha fecha() {
        return new CampoFecha(validador, nombre, valor);
    }
}
