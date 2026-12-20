package com.tecnoweb.correo.core.validacion;

import com.tecnoweb.correo.core.errores.CodigoError;
import com.tecnoweb.correo.core.errores.ErrorAplicacion;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Collectors;

public class ErrorValidacion extends ErrorAplicacion {
    private final Map<String, String> erroresPorCampo;

    public ErrorValidacion(Map<String, String> erroresPorCampo) {
        super(codigoDe(erroresPorCampo), redactar(erroresPorCampo));
        this.erroresPorCampo = new LinkedHashMap<>(erroresPorCampo);
    }

    public Map<String, String> getErroresPorCampo() {
        return Map.copyOf(erroresPorCampo);
    }

    /** E03 si solo faltan campos obligatorios; E04 si hay algún valor con tipo, longitud o formato incorrectos. */
    private static CodigoError codigoDe(Map<String, String> erroresPorCampo) {
        boolean soloFaltantes = erroresPorCampo.values().stream().allMatch("es obligatorio"::equals);
        return soloFaltantes ? CodigoError.E03 : CodigoError.E04;
    }

    private static String redactar(Map<String, String> erroresPorCampo) {
        return erroresPorCampo.entrySet().stream()
                .map(error -> "El campo '" + error.getKey() + "' " + error.getValue() + ".")
                .collect(Collectors.joining(" "));
    }
}
