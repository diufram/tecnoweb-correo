package com.tecnoweb.correo.core.validacion;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.function.Function;

public final class Validador {
    private final Map<String, String> erroresPorCampo = new LinkedHashMap<>();
    private final Function<String, Object> origenDeValores;

    public Validador() {
        this(nombre -> null);
    }

    public Validador(Function<String, Object> origenDeValores) {
        this.origenDeValores = origenDeValores;
    }

    public Campo campo(String nombre) {
        return campo(nombre, origenDeValores.apply(nombre));
    }

    public Campo campo(String nombre, Object valor) {
        return new Campo(this, nombre, valor);
    }

    public void verificar() {
        if (!erroresPorCampo.isEmpty()) {
            throw new ErrorValidacion(erroresPorCampo);
        }
    }

    void rechazar(String nombre, String mensaje) {
        erroresPorCampo.putIfAbsent(nombre, mensaje);
    }
}
