package com.tecnoweb.correo.core.validacion.reglas;

import com.tecnoweb.correo.core.validacion.Regla;
import java.util.Optional;

public class SoloNumeros implements Regla<String> {
    private final Patron patron = new Patron("^\\d+$", "debe contener solo números");

    @Override
    public Optional<String> validar(String valor) {
        return patron.validar(valor);
    }
}
