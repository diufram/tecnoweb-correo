package com.tecnoweb.correo.core.database;

import com.tecnoweb.correo.core.errores.ManejadorDeError;
import com.tecnoweb.correo.core.errores.ResultadoManejo;
import com.tecnoweb.correo.core.logging.Logger;

public class ManejadorErrorBd implements ManejadorDeError<ErrorBaseDatos> {
    @Override
    public Class<ErrorBaseDatos> tipoDeError() {
        return ErrorBaseDatos.class;
    }

    @Override
    public ResultadoManejo manejar(ErrorBaseDatos error, Logger logger) {
        if (error.getTipo().esReintentable()) {
            logger.advertir("Fallo recuperable de la base de datos (" + error.getTipo() + "); se reintentará");
            return ResultadoManejo.reintentarEnSilencio();
        }
        logger.error("Falló una operación con la base de datos (" + error.getTipo() + ")", error);
        return ResultadoManejo.responder(error.getTipo().getMensajeParaUsuario());
    }
}
