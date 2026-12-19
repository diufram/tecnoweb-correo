package com.tecnoweb.correo.core.validacion.reglas;

import com.tecnoweb.correo.core.validacion.Regla;
import java.util.Optional;

public class Longitud implements Regla<String> {
    private final int minimo;
    private final int maximo;

    public Longitud(int minimo, int maximo) {
        this.minimo = minimo;
        this.maximo = maximo;
    }

    @Override
    public Optional<String> validar(String valor) {
        boolean fueraDeRango = valor != null && (valor.length() < minimo || valor.length() > maximo);
        return fueraDeRango
                ? Optional.of("debe tener entre " + minimo + " y " + maximo + " caracteres")
                : Optional.empty();
    }
}
