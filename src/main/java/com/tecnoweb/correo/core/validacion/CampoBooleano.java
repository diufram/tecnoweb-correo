package com.tecnoweb.correo.core.validacion;

import java.util.List;

public final class CampoBooleano extends CampoValidable<Boolean, CampoBooleano> {
    CampoBooleano(Validador validador, String nombre, Object valorCrudo) {
        super(validador, nombre, valorCrudo);
    }

    @Override
    CampoBooleano este() {
        return this;
    }

    @Override
    Boolean convertir(Object valorCrudo) {
        if (!(valorCrudo instanceof Boolean valor)) {
            throw new TipoInvalido("debe ser true o false");
        }
        return valor;
    }

    @Override
    List<Regla<Boolean>> reglas() {
        return List.of();
    }
}
