package com.tecnoweb.correo.core.errores;

import com.tecnoweb.correo.core.logging.Logger;

public class ManejadorErrorInesperado implements ManejadorDeError<Throwable> {
    public static final String MENSAJE_PARA_USUARIO = "Ocurrió un error, inténtalo nuevamente.";

    @Override
    public Class<Throwable> tipoDeError() {
        return Throwable.class;
    }

    @Override
    public ResultadoManejo manejar(Throwable error, Logger logger) {
        logger.error("Error inesperado: " + error.getMessage(), error);
        return ResultadoManejo.responder(MENSAJE_PARA_USUARIO);
    }
}
