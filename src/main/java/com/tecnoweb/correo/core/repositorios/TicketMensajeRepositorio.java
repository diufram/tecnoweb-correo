package com.tecnoweb.correo.core.repositorios;

import com.tecnoweb.correo.core.database.Transacciones;
import com.tecnoweb.correo.core.models.TicketMensaje;
import java.util.List;
import java.util.Optional;

public class TicketMensajeRepositorio {
    private final Transacciones transacciones;

    public TicketMensajeRepositorio(Transacciones transacciones) {
        this.transacciones = transacciones;
    }

    public TicketMensaje crear(TicketMensaje TicketMensaje) {
        return transacciones.ejecutar(gestor -> {
            gestor.persist(TicketMensaje);
            return TicketMensaje;
        });
    }

    public TicketMensaje actualizar(TicketMensaje TicketMensaje) {
        return transacciones.ejecutar(gestor -> gestor.merge(TicketMensaje));
    }

    public Optional<TicketMensaje> buscarPorId(Long id) {
        return transacciones.ejecutar(gestor -> Optional.ofNullable(gestor.find(TicketMensaje.class, id)));
    }

    public List<TicketMensaje> listar() {
        return transacciones.ejecutar(gestor -> gestor
                .createQuery("SELECT e FROM TicketMensaje e ORDER BY e.id", TicketMensaje.class)
                .getResultList());
    }
}
