package com.tecnoweb.correo.core.errores;

import com.tecnoweb.correo.core.logging.Logger;

public interface ManejadorDeError<E extends Throwable> {
    Class<E> tipoDeError();

    ResultadoManejo manejar(E error, Logger logger);
}
