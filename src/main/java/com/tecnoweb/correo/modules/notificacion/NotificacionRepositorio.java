package com.tecnoweb.correo.modules.notificacion;

import com.tecnoweb.correo.core.database.ConexionBd;
import com.tecnoweb.correo.core.database.models.Notificacion;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityTransaction;
import java.util.List;
import java.util.function.Supplier;

public class NotificacionRepositorio {
    private final Supplier<EntityManager> fabricaGestores;

    public NotificacionRepositorio() {
        this(ConexionBd::getGestorEntidades);
    }

    public NotificacionRepositorio(Supplier<EntityManager> fabricaGestores) {
        this.fabricaGestores = fabricaGestores;
    }

    public List<Notificacion> listar() {
        EntityManager gestor = fabricaGestores.get();
        try {
            return gestor.createQuery("SELECT n FROM Notificacion n JOIN FETCH n.ticket ORDER BY n.id",
                            Notificacion.class)
                    .getResultList();
        } finally {
            gestor.close();
        }
    }

    public List<Notificacion> listarPorTicket(long ticketId) {
        EntityManager gestor = fabricaGestores.get();
        try {
            return gestor.createQuery(
                            "SELECT n FROM Notificacion n JOIN FETCH n.ticket WHERE n.ticket.id = :ticketId "
                                    + "ORDER BY n.id",
                            Notificacion.class)
                    .setParameter("ticketId", ticketId)
                    .getResultList();
        } finally {
            gestor.close();
        }
    }

    public Notificacion crear(Notificacion notificacion) {
        EntityManager gestor = fabricaGestores.get();
        EntityTransaction transaccion = gestor.getTransaction();
        try {
            transaccion.begin();
            gestor.persist(notificacion);
            transaccion.commit();
            return notificacion;
        } catch (RuntimeException ex) {
            if (transaccion.isActive()) {
                transaccion.rollback();
            }
            throw ex;
        } finally {
            gestor.close();
        }
    }
}
