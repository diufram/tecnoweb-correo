package com.tecnoweb.correo.core.comandos;

import com.tecnoweb.correo.core.errores.CodigoError;
import com.tecnoweb.correo.core.errores.ErrorAplicacion;

public class ErrorComando extends ErrorAplicacion {
    /** Sintaxis inválida del asunto (E01). */
    public ErrorComando(String mensaje) {
        super(CodigoError.E01, mensaje);
    }

    public ErrorComando(CodigoError codigo, String mensaje) {
        super(codigo, mensaje);
    }
}
