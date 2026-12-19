package com.tecnoweb.correo.core.errores;

import com.tecnoweb.correo.core.logging.Logger;
import java.util.List;

public class ManejadorDeErrores {
    private final List<ManejadorDeError<? extends Throwable>> manejadores;
    private final Logger logger;

    public ManejadorDeErrores(List<ManejadorDeError<? extends Throwable>> manejadores, Logger logger) {
        this.manejadores = List.copyOf(manejadores);
        this.logger = logger;
    }

    public ResultadoManejo manejar(Throwable error) {
        return manejadorPara(error).manejar(error, logger);
    }

    @SuppressWarnings("unchecked")
    private ManejadorDeError<Throwable> manejadorPara(Throwable error) {
        return (ManejadorDeError<Throwable>) manejadores.stream()
                .filter(manejador -> manejador.tipoDeError().isInstance(error))
                .findFirst()
                .orElseThrow(() -> new IllegalStateException("No hay un manejador registrado para "
                        + error.getClass().getName()));
    }
}
