package com.tecnoweb.correo.core.repositorios;

import com.tecnoweb.correo.core.database.Transacciones;
import com.tecnoweb.correo.core.models.TicketHistorial;
import java.util.List;
import java.util.Optional;

public class TicketHistorialRepositorio {
    private final Transacciones transacciones;

    public TicketHistorialRepositorio(Transacciones transacciones) {
        this.transacciones = transacciones;
    }

    public TicketHistorial crear(TicketHistorial TicketHistorial) {
        return transacciones.ejecutar(gestor -> {
            gestor.persist(TicketHistorial);
            return TicketHistorial;
        });
    }

    public TicketHistorial actualizar(TicketHistorial TicketHistorial) {
        return transacciones.ejecutar(gestor -> gestor.merge(TicketHistorial));
    }

    public Optional<TicketHistorial> buscarPorId(Long id) {
        return transacciones.ejecutar(gestor -> Optional.ofNullable(gestor.find(TicketHistorial.class, id)));
    }

    public List<TicketHistorial> listar() {
        return transacciones.ejecutar(gestor -> gestor
                .createQuery("SELECT e FROM TicketHistorial e ORDER BY e.id", TicketHistorial.class)
                .getResultList());
    }
}
