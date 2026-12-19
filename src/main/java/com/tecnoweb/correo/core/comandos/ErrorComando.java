package com.tecnoweb.correo.core.comandos;

import com.tecnoweb.correo.core.errores.ErrorAplicacion;

public class ErrorComando extends ErrorAplicacion {
    public ErrorComando(String mensaje) {
        super(mensaje);
    }
}
