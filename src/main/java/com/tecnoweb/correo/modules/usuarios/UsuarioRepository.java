package com.tecnoweb.correo.modules.usuarios;

import com.tecnoweb.correo.shared.infra.db.HibernateUtil;
import com.tecnoweb.correo.shared.infra.db.models.Cliente;
import jakarta.persistence.EntityManager;

public class UsuarioRepository {

    public boolean verificarEmail(String email) {
        if (email == null || email.isBlank()) {
            return false;
        }

        EntityManager em = HibernateUtil.getEntityManager();
        try {
            Long count = em.createQuery(
                    "SELECT COUNT(u) FROM User u WHERE LOWER(u.email) = LOWER(:email)",
                    Long.class
            ).setParameter("email", email).getSingleResult();
            return count > 0;
        } finally {
            em.close();
        }
    }

    public Cliente create(Cliente cliente) {
        EntityManager em = HibernateUtil.getEntityManager();
        try {
            em.getTransaction().begin();
            em.persist(cliente);
            em.getTransaction().commit();
            return cliente;
        } catch (Exception e) {
            if (em.getTransaction().isActive()) {
                em.getTransaction().rollback();
            }
            throw e;
        } finally {
            em.close();
        }
    }
}
