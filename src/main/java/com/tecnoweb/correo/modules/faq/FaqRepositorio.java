package com.tecnoweb.correo.modules.faq;

import com.tecnoweb.correo.core.database.ConexionBd;
import com.tecnoweb.correo.core.database.models.Faq;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityTransaction;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;

public class FaqRepositorio {
    private final Supplier<EntityManager> fabricaGestores;

    public FaqRepositorio() {
        this(ConexionBd::getGestorEntidades);
    }

    public FaqRepositorio(Supplier<EntityManager> fabricaGestores) {
        this.fabricaGestores = fabricaGestores;
    }

    public List<Faq> listar() {
        EntityManager gestor = fabricaGestores.get();
        try {
            return gestor.createQuery("SELECT x FROM Faq x ORDER BY x.id", Faq.class).getResultList();
        } finally {
            gestor.close();
        }
    }

    public List<Faq> listarPorActivo(boolean activo) {
        EntityManager gestor = fabricaGestores.get();
        try {
            return gestor.createQuery("SELECT x FROM Faq x WHERE x.activo = :activo ORDER BY x.id", Faq.class)
                    .setParameter("activo", activo)
                    .getResultList();
        } finally {
            gestor.close();
        }
    }

    public Optional<Faq> buscarPorId(long id) {
        EntityManager gestor = fabricaGestores.get();
        try {
            return Optional.ofNullable(gestor.find(Faq.class, id));
        } finally {
            gestor.close();
        }
    }

    public Faq crear(Faq entidad) {
        EntityManager gestor = fabricaGestores.get();
        EntityTransaction transaccion = gestor.getTransaction();
        try {
            transaccion.begin();
            gestor.persist(entidad);
            transaccion.commit();
            return entidad;
        } catch (RuntimeException ex) {
            if (transaccion.isActive()) {
                transaccion.rollback();
            }
            throw ex;
        } finally {
            gestor.close();
        }
    }

    public void actualizar(Faq entidad) {
        EntityManager gestor = fabricaGestores.get();
        EntityTransaction transaccion = gestor.getTransaction();
        try {
            transaccion.begin();
            gestor.createQuery(
                            "UPDATE Faq x SET x.pregunta = :pregunta, x.respuesta = :respuesta, x.activo = :activo, "
                                    + "x.fechaActualizacion = :ahora WHERE x.id = :id")
                    .setParameter("pregunta", entidad.getPregunta())
                    .setParameter("respuesta", entidad.getRespuesta())
                    .setParameter("activo", entidad.isActivo())
                    .setParameter("ahora", LocalDateTime.now())
                    .setParameter("id", entidad.getId())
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

    public void desactivar(long id) {
        EntityManager gestor = fabricaGestores.get();
        EntityTransaction transaccion = gestor.getTransaction();
        try {
            transaccion.begin();
            gestor.createQuery("UPDATE Faq x SET x.activo = false, x.fechaActualizacion = :ahora WHERE x.id = :id")
                    .setParameter("ahora", LocalDateTime.now())
                    .setParameter("id", id)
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
