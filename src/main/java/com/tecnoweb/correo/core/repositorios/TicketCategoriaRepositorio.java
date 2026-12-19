package com.tecnoweb.correo.core.repositorios;

import com.tecnoweb.correo.core.database.Transacciones;
import com.tecnoweb.correo.core.models.TicketCategoria;
import java.util.List;

public class TicketCategoriaRepositorio {
    private final Transacciones transacciones;

    public TicketCategoriaRepositorio(Transacciones transacciones) {
        this.transacciones = transacciones;
    }

    public TicketCategoria crear(TicketCategoria TicketCategoria) {
        return transacciones.ejecutar(gestor -> {
            gestor.persist(TicketCategoria);
            return TicketCategoria;
        });
    }

    public List<TicketCategoria> listar() {
        return transacciones.ejecutar(gestor -> gestor
                .createQuery("SELECT e FROM TicketCategoria e", TicketCategoria.class)
                .getResultList());
    }
}
