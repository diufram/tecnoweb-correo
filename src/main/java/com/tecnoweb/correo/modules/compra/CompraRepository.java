package com.tecnoweb.correo.modules.compra;

import com.tecnoweb.correo.shared.infra.db.HibernateUtil;
import com.tecnoweb.correo.shared.infra.db.models.Compra;
import jakarta.persistence.EntityManager;

public class CompraRepository {
    public Compra save(Compra compra) {
        EntityManager em = HibernateUtil.getEntityManager();
        try {
            em.getTransaction().begin();
            em.persist(compra);
            em.getTransaction().commit();
            return compra;
        } finally {
            em.close();
        }
    }

    public Compra findById(Long id) {
        EntityManager em = HibernateUtil.getEntityManager();
        try {
            return em.find(Compra.class, id);
        } finally {
            em.close();
        }
    }
}
