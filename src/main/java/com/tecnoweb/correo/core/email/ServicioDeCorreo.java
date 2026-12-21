package com.tecnoweb.correo.core.email;

import com.tecnoweb.correo.core.logging.Logger;

/**
 * Contexto del patrón Estrategia: revisa el buzón con el proveedor configurado (gmail o propio) y pasa cada correo
 * por el mismo {@link ProcesadorDeCorreo}. Lo ejecuta periódicamente el planificador de Main.
 */
public class ServicioDeCorreo {
    private final ProveedorDeCorreo proveedor;
    private final ProcesadorDeCorreo procesador;
    private final Logger logger;

    public ServicioDeCorreo(ProveedorDeCorreo proveedor, ProcesadorDeCorreo procesador, Logger logger) {
        this.proveedor = proveedor;
        this.procesador = procesador;
        this.logger = logger;
    }

    /** Nunca lanza: si una tarea programada lanza, el planificador la cancela para siempre. */
    public void revisarBuzon() {
        try {
            proveedor.lector().leerPendientes(procesador::procesar);
        } catch (Throwable error) {
            logger.error("Falló la revisión del buzón; se reintentará en la siguiente vuelta: " + error.getMessage(),
                    error);
        }
    }
}
