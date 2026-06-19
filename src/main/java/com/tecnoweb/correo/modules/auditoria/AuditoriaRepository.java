package com.tecnoweb.correo.modules.auditoria;

import com.tecnoweb.correo.shared.infra.db.HibernateUtil;
import com.tecnoweb.correo.shared.infra.db.models.Auditoria;
import com.tecnoweb.correo.shared.infra.db.models.Propietario;
import com.tecnoweb.correo.shared.infra.db.models.Usuario;
import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class AuditoriaRepository {

    public void registrarAccion(Auditoria auditoria) {
        EntityManager em = HibernateUtil.getEntityManager();
        try {
            em.getTransaction().begin();
            em.persist(auditoria);
            em.getTransaction().commit();
        } catch (Exception e) {
            if (em.getTransaction().isActive()) {
                em.getTransaction().rollback();
            }
            throw e;
        } finally {
            em.close();
        }
    }

    public Usuario findUsuarioByEmail(String email) {
        EntityManager em = HibernateUtil.getEntityManager();
        try {
            List<Usuario> usuarios = em.createQuery(
                    "SELECT u FROM Usuario u WHERE LOWER(u.email) = LOWER(:email)",
                    Usuario.class
            ).setParameter("email", email).setMaxResults(1).getResultList();
            return usuarios.isEmpty() ? null : usuarios.get(0);
        } finally {
            em.close();
        }
    }

    public Propietario findPropietarioByEmail(String email) {
        if (email == null || email.isBlank()) {
            return null;
        }
        EntityManager em = HibernateUtil.getEntityManager();
        try {
            List<Propietario> propietarios = em.createQuery(
                    "SELECT p FROM Propietario p WHERE LOWER(p.email) = LOWER(:email)",
                    Propietario.class
            ).setParameter("email", email).setMaxResults(1).getResultList();
            return propietarios.isEmpty() ? null : propietarios.get(0);
        } finally {
            em.close();
        }
    }

    public Propietario findPropietario() {
        EntityManager em = HibernateUtil.getEntityManager();
        try {
            List<Propietario> propietarios = em.createQuery(
                    "SELECT p FROM Propietario p ORDER BY p.id ASC",
                    Propietario.class
            ).setMaxResults(1).getResultList();
            return propietarios.isEmpty() ? null : propietarios.get(0);
        } finally {
            em.close();
        }
    }

    public List<Auditoria> filtrarAuditoria(String accion, LocalDateTime desde, LocalDateTime hasta, String emailUsuario) {
        EntityManager em = HibernateUtil.getEntityManager();
        try {
            StringBuilder jpql = new StringBuilder(
                    "SELECT DISTINCT a FROM Auditoria a JOIN FETCH a.usuario u WHERE 1=1"
            );
            Map<String, Object> params = new HashMap<>();

            if (accion != null && !accion.isBlank()) {
                jpql.append(" AND LOWER(a.accion) = LOWER(:accion)");
                params.put("accion", accion);
            }
            if (desde != null) {
                jpql.append(" AND a.fechaHora >= :desde");
                params.put("desde", desde);
            }
            if (hasta != null) {
                jpql.append(" AND a.fechaHora <= :hasta");
                params.put("hasta", hasta);
            }
            if (emailUsuario != null && !emailUsuario.isBlank()) {
                jpql.append(" AND LOWER(u.email) = LOWER(:emailUsuario)");
                params.put("emailUsuario", emailUsuario);
            }

            jpql.append(" ORDER BY a.fechaHora DESC");

            TypedQuery<Auditoria> query = em.createQuery(jpql.toString(), Auditoria.class);
            params.forEach(query::setParameter);
            return query.getResultList();
        } finally {
            em.close();
        }
    }
}
