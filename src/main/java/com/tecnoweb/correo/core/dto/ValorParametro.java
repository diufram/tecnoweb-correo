package com.tecnoweb.correo.core.dto;

public final class ValorParametro {
    private static final ValorParametro VACIO = new ValorParametro(TipoParametro.VACIO, "");

    private final TipoParametro tipo;
    private final String valorCrudo;

    private ValorParametro(TipoParametro tipo, String valorCrudo) {
        this.tipo = tipo;
        this.valorCrudo = valorCrudo;
    }

    public static ValorParametro deTexto(String valor) {
        return new ValorParametro(TipoParametro.TEXTO, valor);
    }

    public static ValorParametro deEntero(String valor) {
        return new ValorParametro(TipoParametro.ENTERO, valor);
    }

    public static ValorParametro deBooleano(String valor) {
        return new ValorParametro(TipoParametro.BOOLEANO, valor);
    }

    public static ValorParametro vacio() {
        return VACIO;
    }

    public TipoParametro getTipo() {
        return tipo;
    }

    public String getValorCrudo() {
        return valorCrudo;
    }

    public boolean esVacio() {
        return tipo == TipoParametro.VACIO;
    }

    @Override
    public String toString() {
        return tipo + ":" + valorCrudo;
    }
}
