package com.tecnoweb.correo.core.validacion.reglas;

import com.tecnoweb.correo.core.validacion.Regla;
import java.util.List;
import java.util.Optional;

public class Todas<T> implements Regla<T> {
    private final List<Regla<T>> reglas;

    @SafeVarargs
    public Todas(Regla<T>... reglas) {
        this.reglas = List.of(reglas);
    }

    @Override
    public Optional<String> validar(T valor) {
        return reglas.stream()
                .map(regla -> regla.validar(valor))
                .flatMap(Optional::stream)
                .findFirst();
    }
}
