package com.tecnoweb.correo.core.dto;

import java.util.Collections;
import java.util.List;

/**
 * Typed parameter value parsed from a {@code key=value} mail command argument.
 */
public final class ValorParametro {

    private final TipoParametro type;
    private final String rawValue;
    private final List<String> listValues;

    private ValorParametro(TipoParametro type, String rawValue, List<String> listValues) {
        this.type = type;
        this.rawValue = rawValue;
        this.listValues = listValues == null ? List.of() : Collections.unmodifiableList(List.copyOf(listValues));
    }

    public static ValorParametro deTexto(String value) {
        return new ValorParametro(TipoParametro.TEXTO, value == null ? "" : value, List.of());
    }

    public static ValorParametro deEntero(String value) {
        return new ValorParametro(TipoParametro.ENTERO, value, List.of());
    }

    public static ValorParametro deBooleano(String value) {
        return new ValorParametro(TipoParametro.BOOLEANO, value, List.of());
    }

    public static ValorParametro deListaEnteros(List<String> values) {
        return new ValorParametro(TipoParametro.LISTA_ENTEROS, null, values);
    }

    public static ValorParametro deListaTextos(List<String> values) {
        return new ValorParametro(TipoParametro.LISTA_TEXTOS, null, values);
    }

    public static ValorParametro listaVacia() {
        return new ValorParametro(TipoParametro.LISTA_VACIA, null, List.of());
    }

    public TipoParametro getTipo() {
        return type;
    }

    public String getValorCrudo() {
        return rawValue;
    }

    public List<String> getValoresLista() {
        return listValues;
    }

    public boolean esLista() {
        return type == TipoParametro.LISTA_ENTEROS || type == TipoParametro.LISTA_TEXTOS || type == TipoParametro.LISTA_VACIA;
    }

    @Override
    public String toString() {
        if (esLista()) {
            return type + ":" + listValues;
        }
        return type + ":" + rawValue;
    }
}

