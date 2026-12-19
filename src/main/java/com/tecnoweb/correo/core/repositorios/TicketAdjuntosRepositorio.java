package com.tecnoweb.correo.core.repositorios;

import com.tecnoweb.correo.core.database.Transacciones;
import com.tecnoweb.correo.core.models.TicketAdjuntos;
import java.util.List;
import java.util.Optional;

public class TicketAdjuntosRepositorio {
    private final Transacciones transacciones;

    public TicketAdjuntosRepositorio(Transacciones transacciones) {
        this.transacciones = transacciones;
    }

    public TicketAdjuntos crear(TicketAdjuntos TicketAdjuntos) {
        return transacciones.ejecutar(gestor -> {
            gestor.persist(TicketAdjuntos);
            return TicketAdjuntos;
        });
    }

    public TicketAdjuntos actualizar(TicketAdjuntos TicketAdjuntos) {
        return transacciones.ejecutar(gestor -> gestor.merge(TicketAdjuntos));
    }

    public Optional<TicketAdjuntos> buscarPorId(Long id) {
        return transacciones.ejecutar(gestor -> Optional.ofNullable(gestor.find(TicketAdjuntos.class, id)));
    }

    public List<TicketAdjuntos> listar() {
        return transacciones.ejecutar(gestor -> gestor
                .createQuery("SELECT e FROM TicketAdjuntos e ORDER BY e.id", TicketAdjuntos.class)
                .getResultList());
    }
}
