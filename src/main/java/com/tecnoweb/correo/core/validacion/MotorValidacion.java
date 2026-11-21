package com.tecnoweb.correo.core.validacion;

import com.tecnoweb.correo.core.dto.ComandoDTO;
import com.tecnoweb.correo.core.dto.ValorParametro;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** Valida solo lo básico de cada campo: que venga (si es obligatorio) y que sea del tipo correcto. */
public final class MotorValidacion {

    /**
     * @throws ErrorValidacion con el mensaje del primer campo que falla, en el orden del esquema
     */
    public Parametros validar(List<Campo> campos, ComandoDTO comando) {
        Map<String, ValorParametro> validos = new LinkedHashMap<>();
        for (Campo campo : campos) {
            ValorParametro valor = comando.getParametro(campo.nombre());
            if (valor == null) {
                if (campo.obligatorio()) {
                    throw new ErrorValidacion("El campo '" + campo.nombre() + "' es obligatorio.");
                }
                continue;
            }
            if (!campo.tipo().acepta(valor)) {
                throw new ErrorValidacion(campo.tipo().mensaje(campo.nombre()));
            }
            validos.put(campo.nombre(), valor);
        }
        return Parametros.de(validos);
    }
}
