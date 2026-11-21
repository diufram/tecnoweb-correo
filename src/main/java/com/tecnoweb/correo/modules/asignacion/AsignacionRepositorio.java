package com.tecnoweb.correo.modules.asignacion;

import com.tecnoweb.correo.core.database.ConexionBd;
import com.tecnoweb.correo.core.database.models.Asignacion;
import com.tecnoweb.correo.core.database.models.Ticket;
import com.tecnoweb.correo.core.database.models.Usuario;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityTransaction;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;

public class AsignacionRepositorio {
    private final Supplier<EntityManager> fabricaGestores;

    public AsignacionRepositorio() {
        this(ConexionBd::getGestorEntidades);
    }

    public AsignacionRepositorio(Supplier<EntityManager> fabricaGestores) {
        this.fabricaGestores = fabricaGestores;
    }

    public boolean esTecnicoAsignado(long ticketId, String correo) {
        EntityManager gestor = fabricaGestores.get();
        try {
            return gestor.createQuery(
                            "SELECT COUNT(a) FROM Asignacion a WHERE a.ticket.id = :ticketId "
                                    + "AND a.estado = 'activa' AND LOWER(a.usuario.correo) = LOWER(:correo)",
                            Long.class)
                    .setParameter("ticketId", ticketId)
                    .setParameter("correo", correo)
                    .getSingleResult() > 0;
        } finally {
            gestor.close();
        }
    }

    public Optional<Usuario> buscarTecnicoActivo(long ticketId) {
        EntityManager gestor = fabricaGestores.get();
        try {
            return gestor.createQuery(
                            "SELECT a.usuario FROM Asignacion a WHERE a.ticket.id = :ticketId AND a.estado = 'activa'",
                            Usuario.class)
                    .setParameter("ticketId", ticketId)
                    .getResultStream()
                    .findFirst();
        } finally {
            gestor.close();
        }
    }

    public List<Asignacion> listarActivas() {
        EntityManager gestor = fabricaGestores.get();
        try {
            return gestor.createQuery(
                            "SELECT a FROM Asignacion a JOIN FETCH a.usuario JOIN FETCH a.ticket "
                                    + "WHERE a.estado = 'activa'",
                            Asignacion.class)
                    .getResultList();
        } finally {
            gestor.close();
        }
    }

    public List<Asignacion> listarPorTicket(long ticketId) {
        EntityManager gestor = fabricaGestores.get();
        try {
            return gestor.createQuery(
                            "SELECT a FROM Asignacion a JOIN FETCH a.usuario WHERE a.ticket.id = :ticketId "
                                    + "ORDER BY a.id",
                            Asignacion.class)
                    .setParameter("ticketId", ticketId)
                    .getResultList();
        } finally {
            gestor.close();
        }
    }

    public boolean asignar(long ticketId, long tecnicoId) {
        EntityManager gestor = fabricaGestores.get();
        EntityTransaction transaccion = gestor.getTransaction();
        try {
            transaccion.begin();
            LocalDateTime ahora = LocalDateTime.now();
            int anteriores = gestor.createQuery(
                            "UPDATE Asignacion a SET a.estado = 'reasignada', a.fechaActualizacion = :ahora "
                                    + "WHERE a.ticket.id = :ticketId AND a.estado = 'activa'")
                    .setParameter("ahora", ahora)
                    .setParameter("ticketId", ticketId)
                    .executeUpdate();
            Asignacion nueva = new Asignacion();
            nueva.setTicket(gestor.getReference(Ticket.class, ticketId));
            nueva.setUsuario(gestor.getReference(Usuario.class, tecnicoId));
            nueva.setEstado("activa");
            gestor.persist(nueva);
            gestor.createQuery(
                            "UPDATE Ticket t SET t.estado = 'asignado', t.fechaActualizacion = :ahora "
                                    + "WHERE t.id = :ticketId AND t.estado = 'nuevo'")
                    .setParameter("ahora", ahora)
                    .setParameter("ticketId", ticketId)
                    .executeUpdate();
            transaccion.commit();
            return anteriores > 0;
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
