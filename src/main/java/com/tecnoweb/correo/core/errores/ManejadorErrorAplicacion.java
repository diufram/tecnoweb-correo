package com.tecnoweb.correo.core.errores;

import com.tecnoweb.correo.core.logging.Logger;

public class ManejadorErrorAplicacion implements ManejadorDeError<ErrorAplicacion> {
    @Override
    public Class<ErrorAplicacion> tipoDeError() {
        return ErrorAplicacion.class;
    }

    @Override
    public ResultadoManejo manejar(ErrorAplicacion error, Logger logger) {
        logger.advertir(error.getMessage());
        return ResultadoManejo.responder(error.getMessage(), error.getCodigo());
    }
}
