package com.tecnoweb.correo.core.validacion.reglas;

import com.tecnoweb.correo.core.validacion.Regla;
import java.util.Optional;

public class Maximo implements Regla<Long> {
    private final long maximo;

    public Maximo(long maximo) {
        this.maximo = maximo;
    }

    @Override
    public Optional<String> validar(Long valor) {
        return valor != null && valor > maximo
                ? Optional.of("debe ser menor o igual que " + maximo)
                : Optional.empty();
    }
}
