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
        String detalle = " en " + ErrorBaseDatos.ubicacionDe(error)
                + " | Causa: " + ErrorBaseDatos.describirCausaRaiz(error);
        if (error.getTipo().esReintentable()) {
            String extra = error.getTipo() == ErrorBaseDatos.Tipo.CONEXION
                    ? " | Verifica que la base de datos esté activa y accesible"
                    : "";
            logger.advertir("Fallo recuperable de la base de datos (" + error.getTipo() + ")" + detalle + extra
                    + "; se reintentará");
            return ResultadoManejo.reintentarEnSilencio();
        }
        logger.error("Falló una operación con la base de datos (" + error.getTipo() + ")" + detalle, error);
        return ResultadoManejo.responder(error.getTipo().getMensajeParaUsuario());
    }
}
