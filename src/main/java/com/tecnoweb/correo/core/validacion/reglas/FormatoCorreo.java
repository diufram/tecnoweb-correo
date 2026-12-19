package com.tecnoweb.correo.core.validacion.reglas;

import com.tecnoweb.correo.core.validacion.Regla;
import java.util.Optional;

public class FormatoCorreo implements Regla<String> {
    private final Patron patron = new Patron("^[^@\\s]+@[^@\\s]+\\.[^@\\s]+$", "debe ser un correo válido");

    @Override
    public Optional<String> validar(String valor) {
        return patron.validar(valor);
    }
}
