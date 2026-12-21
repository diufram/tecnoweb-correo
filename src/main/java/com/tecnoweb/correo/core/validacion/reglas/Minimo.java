package com.tecnoweb.correo.core.validacion.reglas;

import com.tecnoweb.correo.core.validacion.Regla;
import java.util.Optional;

public class Minimo implements Regla<Long> {
    private final long minimo;

    public Minimo(long minimo) {
        this.minimo = minimo;
    }

    @Override
    public Optional<String> validar(Long valor) {
        return valor != null && valor < minimo
                ? Optional.of("debe ser mayor o igual que " + minimo)
                : Optional.empty();
    }
}
