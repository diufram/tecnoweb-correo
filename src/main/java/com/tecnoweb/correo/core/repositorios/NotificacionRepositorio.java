package com.tecnoweb.correo.core.repositorios;

import com.tecnoweb.correo.core.database.Transacciones;
import com.tecnoweb.correo.core.models.Notificacion;
import java.util.List;
import java.util.Optional;

public class NotificacionRepositorio {
    private final Transacciones transacciones;

    public NotificacionRepositorio(Transacciones transacciones) {
        this.transacciones = transacciones;
    }

    public Notificacion crear(Notificacion Notificacion) {
        return transacciones.ejecutar(gestor -> {
            gestor.persist(Notificacion);
            return Notificacion;
        });
    }

    public Notificacion actualizar(Notificacion Notificacion) {
        return transacciones.ejecutar(gestor -> gestor.merge(Notificacion));
    }

    public Optional<Notificacion> buscarPorId(Long id) {
        return transacciones.ejecutar(gestor -> Optional.ofNullable(gestor.find(Notificacion.class, id)));
    }

    public List<Notificacion> listar() {
        return transacciones.ejecutar(gestor -> gestor
                .createQuery("SELECT e FROM Notificacion e ORDER BY e.id", Notificacion.class)
                .getResultList());
    }
}
