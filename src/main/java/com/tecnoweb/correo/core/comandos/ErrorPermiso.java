package com.tecnoweb.correo.core.comandos;

import com.tecnoweb.correo.core.errores.ErrorAplicacion;

public class ErrorPermiso extends ErrorAplicacion {
    private static final String MENSAJE = "No tienes permiso para ejecutar este comando.";

    public ErrorPermiso() {
        super(MENSAJE);
    }
}
