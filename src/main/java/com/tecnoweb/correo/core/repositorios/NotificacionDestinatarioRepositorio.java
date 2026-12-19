package com.tecnoweb.correo.core.repositorios;

import com.tecnoweb.correo.core.database.Transacciones;
import com.tecnoweb.correo.core.models.NotificacionDestinatario;
import java.util.List;

public class NotificacionDestinatarioRepositorio {
    private final Transacciones transacciones;

    public NotificacionDestinatarioRepositorio(Transacciones transacciones) {
        this.transacciones = transacciones;
    }

    public NotificacionDestinatario crear(NotificacionDestinatario NotificacionDestinatario) {
        return transacciones.ejecutar(gestor -> {
            gestor.persist(NotificacionDestinatario);
            return NotificacionDestinatario;
        });
    }

    public List<NotificacionDestinatario> listar() {
        return transacciones.ejecutar(gestor -> gestor
                .createQuery("SELECT e FROM NotificacionDestinatario e", NotificacionDestinatario.class)
                .getResultList());
    }
}
