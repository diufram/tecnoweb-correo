package com.tecnoweb.correo.core.validacion;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.time.format.ResolverStyle;
import java.util.List;

public final class CampoFecha extends CampoValidable<LocalDate, CampoFecha> {
    private static final DateTimeFormatter FORMATO_FECHA =
            DateTimeFormatter.ofPattern("uuuu-MM-dd").withResolverStyle(ResolverStyle.STRICT);

    CampoFecha(Validador validador, String nombre, Object valorCrudo) {
        super(validador, nombre, valorCrudo);
    }

    @Override
    CampoFecha este() {
        return this;
    }

    @Override
    LocalDate convertir(Object valorCrudo) {
        try {
            return LocalDate.parse((String) valorCrudo, FORMATO_FECHA);
        } catch (DateTimeParseException | ClassCastException ex) {
            throw new TipoInvalido("debe ser una fecha válida con formato yyyy-MM-dd");
        }
    }

    @Override
    List<Regla<LocalDate>> reglas() {
        return List.of();
    }
}
