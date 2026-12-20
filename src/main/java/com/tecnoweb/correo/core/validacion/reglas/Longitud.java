package com.tecnoweb.correo.core.validacion.reglas;

import com.tecnoweb.correo.core.validacion.Regla;
import java.util.Optional;

public class Longitud implements Regla<String> {
    private final Integer minimo;
    private final Integer maximo;

    public Longitud(Integer minimo, Integer maximo) {
        this.minimo = minimo;
        this.maximo = maximo;
    }

    @Override
    public Optional<String> validar(String valor) {
        if (valor == null || esValida(valor.length())) {
            return Optional.empty();
        }
        return Optional.of(describirLimite());
    }

    private boolean esValida(int largo) {
        return (minimo == null || largo >= minimo) && (maximo == null || largo <= maximo);
    }

    private String describirLimite() {
        if (minimo != null && maximo != null) {
            return "debe tener entre " + minimo + " y " + maximo + " caracteres";
        }
        return minimo != null
                ? "debe tener al menos " + minimo + " caracteres"
                : "debe tener como máximo " + maximo + " caracteres";
    }
}
