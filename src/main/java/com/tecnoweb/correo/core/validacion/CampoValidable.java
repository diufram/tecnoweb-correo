package com.tecnoweb.correo.core.validacion;

import com.tecnoweb.correo.core.validacion.reglas.Obligatorio;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public abstract class CampoValidable<T, C extends CampoValidable<T, C>> {
    private final Validador validador;
    private final String nombre;
    private final Object valorCrudo;
    private boolean requerido;

    CampoValidable(Validador validador, String nombre, Object valorCrudo) {
        this.validador = validador;
        this.nombre = nombre;
        this.valorCrudo = valorCrudo;
    }

    public C requerido() {
        requerido = true;
        return este();
    }

    public T valor() {
        try {
            T valor = valorCrudo == null ? null : convertir(valorCrudo);
            Optional<String> error = primerError(valor);
            return error.isPresent() ? rechazar(error.get()) : valor;
        } catch (TipoInvalido ex) {
            return rechazar(ex.getMessage());
        }
    }

    abstract C este();

    abstract T convertir(Object valorCrudo);

    abstract List<Regla<T>> reglas();

    private Optional<String> primerError(T valor) {
        List<Regla<T>> aplicables = new ArrayList<>();
        if (requerido) {
            aplicables.add(new Obligatorio<>());
        }
        aplicables.addAll(reglas());
        return aplicables.stream()
                .map(regla -> regla.validar(valor))
                .flatMap(Optional::stream)
                .findFirst();
    }

    private T rechazar(String mensaje) {
        validador.rechazar(nombre, mensaje);
        return null;
    }

    static final class TipoInvalido extends RuntimeException {
        TipoInvalido(String mensaje) {
            super(mensaje, null, false, false);
        }
    }
}
