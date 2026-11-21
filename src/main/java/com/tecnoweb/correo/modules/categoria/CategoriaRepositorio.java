package com.tecnoweb.correo.modules.categoria;

import com.tecnoweb.correo.core.database.ConexionBd;
import com.tecnoweb.correo.core.database.models.Categoria;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityTransaction;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;

public class CategoriaRepositorio {
    private final Supplier<EntityManager> fabricaGestores;

    public CategoriaRepositorio() {
        this(ConexionBd::getGestorEntidades);
    }

    public CategoriaRepositorio(Supplier<EntityManager> fabricaGestores) {
        this.fabricaGestores = fabricaGestores;
    }

    public List<Categoria> listar() {
        EntityManager gestor = fabricaGestores.get();
        try {
            return gestor.createQuery("SELECT x FROM Categoria x ORDER BY x.id", Categoria.class).getResultList();
        } finally {
            gestor.close();
        }
    }

    public List<Categoria> listarPorActivo(boolean activo) {
        EntityManager gestor = fabricaGestores.get();
        try {
            return gestor.createQuery("SELECT x FROM Categoria x WHERE x.activo = :activo ORDER BY x.id", Categoria.class)
                    .setParameter("activo", activo)
                    .getResultList();
        } finally {
            gestor.close();
        }
    }

    public Optional<Categoria> buscarPorId(long id) {
        EntityManager gestor = fabricaGestores.get();
        try {
            return Optional.ofNullable(gestor.find(Categoria.class, id));
        } finally {
            gestor.close();
        }
    }

    public Categoria crear(Categoria entidad) {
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

    public void actualizar(Categoria entidad) {
        EntityManager gestor = fabricaGestores.get();
        EntityTransaction transaccion = gestor.getTransaction();
        try {
            transaccion.begin();
            gestor.createQuery(
                            "UPDATE Categoria x SET x.nombre = :nombre, x.descripcion = :descripcion, x.activo = :activo, "
                                    + "x.fechaActualizacion = :ahora WHERE x.id = :id")
                    .setParameter("nombre", entidad.getNombre())
                    .setParameter("descripcion", entidad.getDescripcion())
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
            gestor.createQuery("UPDATE Categoria x SET x.activo = false, x.fechaActualizacion = :ahora WHERE x.id = :id")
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
