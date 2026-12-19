package com.tecnoweb.correo.core.validacion;

import java.util.Optional;

@FunctionalInterface
public interface Regla<T> {
    Optional<String> validar(T valor);
}
