package com.tecnoweb.correo.modules.auditoria;

import com.tecnoweb.correo.shared.infra.db.HibernateUtil;
import com.tecnoweb.correo.shared.infra.db.models.Auditoria;
import com.tecnoweb.correo.shared.infra.db.models.User;
import jakarta.persistence.EntityManager;
import java.util.List;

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

    public User findUserByEmail(String email) {
        EntityManager em = HibernateUtil.getEntityManager();
        try {
            List<User> users = em.createQuery(
                    "SELECT u FROM User u WHERE LOWER(u.email) = LOWER(:email)",
                    User.class
            ).setParameter("email", email).setMaxResults(1).getResultList();
            return users.isEmpty() ? null : users.get(0);
        } finally {
            em.close();
        }
    }
}
