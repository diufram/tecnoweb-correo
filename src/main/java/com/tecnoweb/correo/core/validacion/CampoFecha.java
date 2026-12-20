package com.tecnoweb.correo.core.validacion;

import java.time.LocalDate;
import java.util.List;

public final class CampoFecha extends CampoValidable<LocalDate, CampoFecha> {
    CampoFecha(Validador validador, String nombre, Object valorCrudo) {
        super(validador, nombre, valorCrudo);
    }

    @Override
    CampoFecha este() {
        return this;
    }

    @Override
    LocalDate convertir(Object valorCrudo) {
        if (!(valorCrudo instanceof LocalDate fecha)) {
            throw new TipoInvalido("debe ser una fecha válida con formato yyyy-MM-dd");
        }
        return fecha;
    }

    @Override
    List<Regla<LocalDate>> reglas() {
        return List.of();
    }
}
