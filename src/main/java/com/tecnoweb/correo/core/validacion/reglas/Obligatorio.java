package com.tecnoweb.correo.core.validacion.reglas;

import com.tecnoweb.correo.core.validacion.Regla;
import java.util.Optional;

public class Obligatorio<T> implements Regla<T> {
    @Override
    public Optional<String> validar(T valor) {
        return valor == null ? Optional.of("es obligatorio") : Optional.empty();
    }
}
