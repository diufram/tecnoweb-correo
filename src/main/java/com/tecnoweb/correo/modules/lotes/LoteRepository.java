package com.tecnoweb.correo.modules.lotes;

import com.tecnoweb.correo.shared.infra.db.HibernateUtil;
import com.tecnoweb.correo.shared.infra.db.models.Lote;
import jakarta.persistence.EntityManager;
import java.util.List;

public class LoteRepository {

    public List<Lote> findAll() {
        EntityManager em = HibernateUtil.getEntityManager();
        try {
            return em.createQuery("SELECT l FROM Lote l", Lote.class).getResultList();
        } finally {
            em.close();
        }
    }

    public Lote findById(Long id) {
        EntityManager em = HibernateUtil.getEntityManager();
        try {
            return em.find(Lote.class, id);
        } finally {
            em.close();
        }
    }

    public Lote save(Lote lote) {
        EntityManager em = HibernateUtil.getEntityManager();
        try {
            em.getTransaction().begin();
            Lote result = lote.getId() == null ? lote : em.merge(lote);
            if (lote.getId() == null) {
                em.persist(lote);
            }
            em.getTransaction().commit();
            return result;
        } catch (Exception e) {
            if (em.getTransaction().isActive()) em.getTransaction().rollback();
            throw e;
        } finally {
            em.close();
        }
    }

    public boolean softDelete(Long id) {
        EntityManager em = HibernateUtil.getEntityManager();
        try {
            em.getTransaction().begin();
            Lote l = em.find(Lote.class, id);
            if (l == null) {
                em.getTransaction().rollback();
                return false;
            }
            em.remove(l);
            em.getTransaction().commit();
            return true;
        } catch (Exception e) {
            if (em.getTransaction().isActive()) em.getTransaction().rollback();
            throw e;
        } finally {
            em.close();
        }
    }
}
