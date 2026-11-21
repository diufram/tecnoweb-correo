package com.tecnoweb.correo.modules.usuario;

import com.tecnoweb.correo.core.database.ConexionBd;
import com.tecnoweb.correo.core.database.models.Usuario;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityTransaction;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;

public class UsuarioRepositorio {
    private final Supplier<EntityManager> fabricaGestores;

    public UsuarioRepositorio() {
        this(ConexionBd::getGestorEntidades);
    }

    public UsuarioRepositorio(Supplier<EntityManager> fabricaGestores) {
        this.fabricaGestores = fabricaGestores;
    }

    public boolean tieneRol(String correo, String... roles) {
        EntityManager gestor = fabricaGestores.get();
        try {
            return gestor.createQuery(
                            "SELECT COUNT(u) FROM Usuario u "
                                    + "WHERE LOWER(u.correo) = LOWER(:correo) AND u.rol.nombre IN :roles",
                            Long.class)
                    .setParameter("correo", correo)
                    .setParameter("roles", List.of(roles))
                    .getSingleResult() > 0;
        } finally {
            gestor.close();
        }
    }

    public Optional<Usuario> buscarPorCorreo(String correo) {
        EntityManager gestor = fabricaGestores.get();
        try {
            return gestor.createQuery("SELECT u FROM Usuario u JOIN FETCH u.rol WHERE LOWER(u.correo) = LOWER(:correo)", Usuario.class)
                    .setParameter("correo", correo)
                    .getResultStream()
                    .findFirst();
        } finally {
            gestor.close();
        }
    }

    public Optional<Usuario> buscarPorId(long id) {
        EntityManager gestor = fabricaGestores.get();
        try {
            return gestor.createQuery("SELECT u FROM Usuario u JOIN FETCH u.rol WHERE u.id = :id", Usuario.class)
                    .setParameter("id", id)
                    .getResultStream()
                    .findFirst();
        } finally {
            gestor.close();
        }
    }

    public List<Usuario> listar() {
        EntityManager gestor = fabricaGestores.get();
        try {
            return gestor.createQuery("SELECT u FROM Usuario u JOIN FETCH u.rol ORDER BY u.id", Usuario.class)
                    .getResultList();
        } finally {
            gestor.close();
        }
    }

    public Usuario crear(Usuario usuario) {
        EntityManager gestor = fabricaGestores.get();
        EntityTransaction transaccion = gestor.getTransaction();
        try {
            transaccion.begin();
            gestor.persist(usuario);
            transaccion.commit();
            return usuario;
        } catch (RuntimeException ex) {
            if (transaccion.isActive()) {
                transaccion.rollback();
            }
            throw ex;
        } finally {
            gestor.close();
        }
    }

    public void actualizar(Usuario usuario) {
        EntityManager gestor = fabricaGestores.get();
        EntityTransaction transaccion = gestor.getTransaction();
        try {
            transaccion.begin();
            gestor.createQuery(
                            "UPDATE Usuario u SET u.nombre = :nombre, u.apellido = :apellido, u.correo = :correo, "
                                    + "u.contrasenia = :contrasenia, u.activo = :activo, "
                                    + "u.fechaActualizacion = :ahora WHERE u.id = :id")
                    .setParameter("nombre", usuario.getNombre())
                    .setParameter("apellido", usuario.getApellido())
                    .setParameter("correo", usuario.getCorreo())
                    .setParameter("contrasenia", usuario.getContrasenia())
                    .setParameter("activo", usuario.isActivo())
                    .setParameter("ahora", LocalDateTime.now())
                    .setParameter("id", usuario.getId())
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
            gestor.createQuery("UPDATE Usuario u SET u.activo = false, u.fechaActualizacion = :ahora WHERE u.id = :id")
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
