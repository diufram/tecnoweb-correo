package com.tecnoweb.correo.core.validacion;

import java.util.ArrayList;
import java.util.List;

public final class CampoLista<T> extends CampoValidable<List<T>, CampoLista<T>> {
    private final Class<T> tipoDeElemento;
    private final String descripcion;

    CampoLista(Validador validador, String nombre, Object valorCrudo, Class<T> tipoDeElemento, String descripcion) {
        super(validador, nombre, valorCrudo);
        this.tipoDeElemento = tipoDeElemento;
        this.descripcion = descripcion;
    }

    @Override
    CampoLista<T> este() {
        return this;
    }

    @Override
    List<T> convertir(Object valorCrudo) {
        if (!(valorCrudo instanceof List<?> elementos)) {
            throw new TipoInvalido("debe ser una lista " + descripcion + " entre corchetes");
        }
        List<T> convertidos = new ArrayList<>();
        for (Object elemento : elementos) {
            if (!tipoDeElemento.isInstance(elemento)) {
                throw new TipoInvalido("debe ser una lista " + descripcion);
            }
            convertidos.add(tipoDeElemento.cast(elemento));
        }
        return List.copyOf(convertidos);
    }

    @Override
    List<Regla<List<T>>> reglas() {
        return List.of();
    }
}
