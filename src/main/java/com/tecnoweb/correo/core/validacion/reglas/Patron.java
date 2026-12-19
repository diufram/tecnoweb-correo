package com.tecnoweb.correo.core.validacion.reglas;

import com.tecnoweb.correo.core.validacion.Regla;
import java.util.Optional;
import java.util.regex.Pattern;

public class Patron implements Regla<String> {
    private final Pattern patron;
    private final String mensaje;

    public Patron(String expresion, String mensaje) {
        this.patron = Pattern.compile(expresion);
        this.mensaje = mensaje;
    }

    @Override
    public Optional<String> validar(String valor) {
        boolean noCoincide = valor != null && !patron.matcher(valor).matches();
        return noCoincide ? Optional.of(mensaje) : Optional.empty();
    }
}
