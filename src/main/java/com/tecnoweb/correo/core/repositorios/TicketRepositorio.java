package com.tecnoweb.correo.core.repositorios;

import com.tecnoweb.correo.core.database.Transacciones;
import com.tecnoweb.correo.core.models.Ticket;
import java.util.List;
import java.util.Optional;

public class TicketRepositorio {
    private final Transacciones transacciones;

    public TicketRepositorio(Transacciones transacciones) {
        this.transacciones = transacciones;
    }

    public Ticket crear(Ticket Ticket) {
        return transacciones.ejecutar(gestor -> {
            gestor.persist(Ticket);
            return Ticket;
        });
    }

    public Ticket actualizar(Ticket Ticket) {
        return transacciones.ejecutar(gestor -> gestor.merge(Ticket));
    }

    public Optional<Ticket> buscarPorCodigo(String codigo) {
        return transacciones.ejecutar(gestor -> Optional.ofNullable(gestor.find(Ticket.class, codigo)));
    }

    public List<Ticket> listar() {
        return transacciones.ejecutar(gestor -> gestor
                .createQuery("SELECT e FROM Ticket e ORDER BY e.codigo", Ticket.class)
                .getResultList());
    }
}
