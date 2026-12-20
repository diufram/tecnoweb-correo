package com.tecnoweb.correo.core.validacion;

import com.tecnoweb.correo.core.validacion.reglas.Maximo;
import com.tecnoweb.correo.core.validacion.reglas.Minimo;
import java.util.ArrayList;
import java.util.List;

public final class CampoNumero extends CampoValidable<Long, CampoNumero> {
    private final List<Regla<Long>> reglas = new ArrayList<>();

    CampoNumero(Validador validador, String nombre, Object valorCrudo) {
        super(validador, nombre, valorCrudo);
    }

    public CampoNumero minimo(long minimo) {
        reglas.add(new Minimo(minimo));
        return this;
    }

    public CampoNumero maximo(long maximo) {
        reglas.add(new Maximo(maximo));
        return this;
    }

    @Override
    CampoNumero este() {
        return this;
    }

    @Override
    Long convertir(Object valorCrudo) {
        if (!(valorCrudo instanceof Long numero)) {
            throw new TipoInvalido("debe ser un número entero");
        }
        return numero;
    }

    @Override
    List<Regla<Long>> reglas() {
        return reglas;
    }
}
