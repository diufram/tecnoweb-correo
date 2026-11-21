package com.tecnoweb.correo.modules.usuario;

import com.tecnoweb.correo.core.db.ConexionBd;
import com.tecnoweb.correo.core.db.modelos.Usuario;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityTransaction;
import jakarta.persistence.TypedQuery;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;

public class UsuarioRepositorio {

    private static final String CONSULTA_BASE = "SELECT u FROM Usuario u JOIN FETCH u.rol r";

    private final Supplier<EntityManager> fabricaGestores;

    public UsuarioRepositorio() {
        this(ConexionBd::getGestorEntidades);
    }

    public UsuarioRepositorio(Supplier<EntityManager> fabricaGestores) {
        this.fabricaGestores = fabricaGestores;
    }

    public Optional<Usuario> buscarPorId(long id) {
        EntityManager gestor = fabricaGestores.get();
        try {
            return gestor.createQuery(CONSULTA_BASE + " WHERE u.id = :id", Usuario.class)
                    .setParameter("id", id)
                    .getResultStream()
                    .findFirst();
        } finally {
            gestor.close();
        }
    }

    public Optional<Usuario> buscarPorCorreo(String correo) {
        EntityManager gestor = fabricaGestores.get();
        try {
            return gestor.createQuery(CONSULTA_BASE + " WHERE LOWER(u.correo) = LOWER(:correo)", Usuario.class)
                    .setParameter("correo", correo)
                    .getResultStream()
                    .findFirst();
        } finally {
            gestor.close();
        }
    }

    /** @param nombreRol filtro opcional por rol; {@code null} no filtra */
    public List<Usuario> listar(String nombreRol, Boolean activo) {
        StringBuilder consulta = new StringBuilder(CONSULTA_BASE).append(" WHERE 1 = 1");
        if (nombreRol != null) {
            consulta.append(" AND UPPER(r.nombre) = UPPER(:nombreRol)");
        }
        if (activo != null) {
            consulta.append(" AND u.activo = :activo");
        }
        consulta.append(" ORDER BY u.id");

        EntityManager gestor = fabricaGestores.get();
        try {
            TypedQuery<Usuario> query = gestor.createQuery(consulta.toString(), Usuario.class);
            if (nombreRol != null) {
                query.setParameter("nombreRol", nombreRol);
            }
            if (activo != null) {
                query.setParameter("activo", activo);
            }
            return query.getResultList();
        } finally {
            gestor.close();
        }
    }

    /** Inserta o actualiza el usuario y lo devuelve ya con su rol cargado. */
    public Usuario guardar(Usuario usuario) {
        EntityManager gestor = fabricaGestores.get();
        EntityTransaction transaccion = gestor.getTransaction();
        try {
            transaccion.begin();
            Usuario guardado = usuario.getId() == null ? persistir(gestor, usuario) : gestor.merge(usuario);
            transaccion.commit();
            return buscarPorId(guardado.getId()).orElseThrow();
        } catch (RuntimeException ex) {
            if (transaccion.isActive()) {
                transaccion.rollback();
            }
            throw ex;
        } finally {
            gestor.close();
        }
    }

    public long contarDirectoresActivos() {
        EntityManager gestor = fabricaGestores.get();
        try {
            return gestor.createQuery(
                            "SELECT COUNT(u) FROM Usuario u WHERE u.activo = true AND u.rol.nombre = 'DIRECTOR'",
                            Long.class)
                    .getSingleResult();
        } finally {
            gestor.close();
        }
    }

    public boolean tieneAsignacionesActivas(long usuarioId) {
        EntityManager gestor = fabricaGestores.get();
        try {
            Long total = gestor.createQuery(
                            "SELECT COUNT(a) FROM Asignacion a WHERE a.usuario.id = :id AND a.estado = 'activa'",
                            Long.class)
                    .setParameter("id", usuarioId)
                    .getSingleResult();
            return total > 0;
        } finally {
            gestor.close();
        }
    }

    private static Usuario persistir(EntityManager gestor, Usuario usuario) {
        gestor.persist(usuario);
        return usuario;
    }
}
