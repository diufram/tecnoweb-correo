package com.tecnoweb.correo.core.seeders;

import com.tecnoweb.correo.core.logging.Logger;
import com.tecnoweb.correo.core.models.Prioridad;
import java.util.List;

/** peso_nivel ordena la cola de atención: 1 es lo más urgente (ver CU03). */
public class PrioridadSeeder {
    private record PrioridadBase(String codigo, String nombre, int pesoNivel, int slaHorasResolucion) {
    }

    private static final List<PrioridadBase> PRIORIDADES = List.of(
            new PrioridadBase("URGENTE", "Urgente", 1, 4),
            new PrioridadBase("ALTA", "Alta", 2, 8),
            new PrioridadBase("MEDIA", "Media", 3, 24),
            new PrioridadBase("BAJA", "Baja", 4, 72));

    private final Logger logger;

    public PrioridadSeeder(Logger logger) {
        this.logger = logger;
    }

    public void sembrarSiNoExiste() {
        long creadas = PRIORIDADES.stream().filter(this::sembrar).count();
        logger.informar("Prioridades verificadas. Prioridades nuevas insertadas: " + creadas);
    }

    private boolean sembrar(PrioridadBase base) {
        if (Prioridad.buscarPorCodigo(base.codigo()).isPresent()) {
            return false;
        }
        Prioridad prioridad = new Prioridad();
        prioridad.setCodigo(base.codigo());
        prioridad.setNombre(base.nombre());
        prioridad.setPesoNivel(base.pesoNivel());
        prioridad.setSlaHorasResolucion(base.slaHorasResolucion());
        prioridad.setActivo(true);
        prioridad.crear();
        return true;
    }
}
