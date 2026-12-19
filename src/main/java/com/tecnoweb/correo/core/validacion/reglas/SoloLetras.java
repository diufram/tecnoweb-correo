package com.tecnoweb.correo.core.validacion.reglas;

import com.tecnoweb.correo.core.validacion.Regla;
import java.util.Optional;

public class SoloLetras implements Regla<String> {
    private final Patron patron = new Patron("^\\p{L}+([ '\\-]\\p{L}+)*$", "debe contener solo letras");

    @Override
    public Optional<String> validar(String valor) {
        return patron.validar(valor);
    }
}
