package com.tecnoweb.correo.core.validacion;

import com.tecnoweb.correo.core.errores.ErrorAplicacion;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Collectors;

public class ErrorValidacion extends ErrorAplicacion {
    private final Map<String, String> erroresPorCampo;

    public ErrorValidacion(Map<String, String> erroresPorCampo) {
        super(redactar(erroresPorCampo));
        this.erroresPorCampo = new LinkedHashMap<>(erroresPorCampo);
    }

    public Map<String, String> getErroresPorCampo() {
        return Map.copyOf(erroresPorCampo);
    }

    private static String redactar(Map<String, String> erroresPorCampo) {
        return erroresPorCampo.entrySet().stream()
                .map(error -> "El campo '" + error.getKey() + "' " + error.getValue() + ".")
                .collect(Collectors.joining(" "));
    }
}
