package com.tecnoweb.correo.modules.auditoria;

import com.tecnoweb.correo.shared.infra.db.HibernateUtil;
import com.tecnoweb.correo.shared.infra.db.models.Auditoria;
import jakarta.persistence.EntityManager;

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
}
