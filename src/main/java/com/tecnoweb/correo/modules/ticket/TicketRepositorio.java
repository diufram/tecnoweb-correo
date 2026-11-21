package com.tecnoweb.correo.modules.ticket;

import com.tecnoweb.correo.core.database.ConexionBd;
import com.tecnoweb.correo.core.database.models.Categoria;
import com.tecnoweb.correo.core.database.models.Ticket;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityTransaction;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;

public class TicketRepositorio {
    private static final String EMISOR_TECNICO = "tecnico";

    private final Supplier<EntityManager> fabricaGestores;

    public TicketRepositorio() {
        this(ConexionBd::getGestorEntidades);
    }

    public TicketRepositorio(Supplier<EntityManager> fabricaGestores) {
        this.fabricaGestores = fabricaGestores;
    }

    public Optional<Ticket> buscarPorId(long id) {
        EntityManager gestor = fabricaGestores.get();
        try {
            return gestor.createQuery(
                            "SELECT t FROM Ticket t JOIN FETCH t.solicitante JOIN FETCH t.conversacion "
                                    + "LEFT JOIN FETCH t.categoria WHERE t.id = :id",
                            Ticket.class)
                    .setParameter("id", id)
                    .getResultStream()
                    .findFirst();
        } finally {
            gestor.close();
        }
    }

    public List<Ticket> listar() {
        EntityManager gestor = fabricaGestores.get();
        try {
            return gestor.createQuery(
                            "SELECT t FROM Ticket t JOIN FETCH t.solicitante JOIN FETCH t.conversacion "
                                    + "LEFT JOIN FETCH t.categoria ORDER BY t.id",
                            Ticket.class)
                    .getResultList();
        } finally {
            gestor.close();
        }
    }

    public Optional<Ticket> buscarPorConversacion(long conversacionId) {
        EntityManager gestor = fabricaGestores.get();
        try {
            return gestor.createQuery(
                            "SELECT t FROM Ticket t JOIN FETCH t.conversacion WHERE t.conversacion.id = :conversacionId",
                            Ticket.class)
                    .setParameter("conversacionId", conversacionId)
                    .getResultStream()
                    .findFirst();
        } finally {
            gestor.close();
        }
    }

    public Ticket crear(Ticket ticket) {
        EntityManager gestor = fabricaGestores.get();
        EntityTransaction transaccion = gestor.getTransaction();
        try {
            transaccion.begin();
            gestor.persist(ticket);
            gestor.createQuery(
                            "UPDATE Conversacion c SET c.estado = 'escalada', c.fechaActualizacion = :ahora "
                                    + "WHERE c.id = :id")
                    .setParameter("ahora", LocalDateTime.now())
                    .setParameter("id", ticket.getConversacion().getId())
                    .executeUpdate();
            transaccion.commit();
            return ticket;
        } catch (RuntimeException ex) {
            if (transaccion.isActive()) {
                transaccion.rollback();
            }
            throw ex;
        } finally {
            gestor.close();
        }
    }

    public void registrarRespuesta(long ticketId, String emisor, String texto) {
        EntityManager gestor = fabricaGestores.get();
        EntityTransaction transaccion = gestor.getTransaction();
        try {
            transaccion.begin();
            LocalDateTime ahora = LocalDateTime.now();
            gestor.createQuery(
                            "INSERT INTO Mensaje (conversacion, emisor, contenido, fechaCreacion, fechaActualizacion) "
                                    + "SELECT t.conversacion, :emisor, :contenido, :ahora, :ahora "
                                    + "FROM Ticket t WHERE t.id = :id")
                    .setParameter("emisor", emisor)
                    .setParameter("contenido", texto)
                    .setParameter("ahora", ahora)
                    .setParameter("id", ticketId)
                    .executeUpdate();
            gestor.createQuery(
                            "UPDATE Ticket t SET t.estado = :estado, t.fechaActualizacion = :ahora WHERE t.id = :id")
                    .setParameter("estado", EMISOR_TECNICO.equals(emisor) ? "pendiente" : "en_proceso")
                    .setParameter("ahora", ahora)
                    .setParameter("id", ticketId)
                    .executeUpdate();
            transaccion.commit();
        } catch (RuntimeException ex) {
            if (transaccion.isActive()) {
                transaccion.rollback();
            }
            throw ex;
        } finally {
            gestor.close();
        }
    }

    public void clasificar(long ticketId, long categoriaId) {
        EntityManager gestor = fabricaGestores.get();
        EntityTransaction transaccion = gestor.getTransaction();
        try {
            transaccion.begin();
            gestor.createQuery(
                            "UPDATE Ticket t SET t.categoria = :categoria, t.fechaActualizacion = :ahora "
                                    + "WHERE t.id = :id")
                    .setParameter("categoria", gestor.getReference(Categoria.class, categoriaId))
                    .setParameter("ahora", LocalDateTime.now())
                    .setParameter("id", ticketId)
                    .executeUpdate();
            transaccion.commit();
        } catch (RuntimeException ex) {
            if (transaccion.isActive()) {
                transaccion.rollback();
            }
            throw ex;
        } finally {
            gestor.close();
        }
    }

    public void resolver(long ticketId) {
        EntityManager gestor = fabricaGestores.get();
        EntityTransaction transaccion = gestor.getTransaction();
        try {
            transaccion.begin();
            LocalDateTime ahora = LocalDateTime.now();
            gestor.createQuery(
                            "UPDATE Ticket t SET t.estado = 'resuelto', t.fechaResuelto = :ahora, "
                                    + "t.fechaActualizacion = :ahora WHERE t.id = :id")
                    .setParameter("ahora", ahora)
                    .setParameter("id", ticketId)
                    .executeUpdate();
            transaccion.commit();
        } catch (RuntimeException ex) {
            if (transaccion.isActive()) {
                transaccion.rollback();
            }
            throw ex;
        } finally {
            gestor.close();
        }
    }

    public void cerrar(long ticketId) {
        EntityManager gestor = fabricaGestores.get();
        EntityTransaction transaccion = gestor.getTransaction();
        try {
            transaccion.begin();
            gestor.createQuery(
                            "UPDATE Ticket t SET t.estado = 'cerrado', t.fechaActualizacion = :ahora WHERE t.id = :id")
                    .setParameter("ahora", LocalDateTime.now())
                    .setParameter("id", ticketId)
                    .executeUpdate();
            transaccion.commit();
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
