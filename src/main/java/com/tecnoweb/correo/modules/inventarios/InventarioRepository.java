package com.tecnoweb.correo.modules.inventarios;

import com.tecnoweb.correo.shared.infra.db.HibernateUtil;
import com.tecnoweb.correo.shared.infra.db.models.Inventario;
import com.tecnoweb.correo.shared.infra.db.models.Lote;
import com.tecnoweb.correo.shared.infra.db.models.Producto;
import jakarta.persistence.EntityManager;
import java.util.List;

public class InventarioRepository {

    public List<Inventario> findAll() {
        EntityManager em = HibernateUtil.getEntityManager();
        try {
            return em.createQuery("SELECT i FROM Inventario i", Inventario.class).getResultList();
        } finally {
            em.close();
        }
    }

    public Inventario findById(Long id) {
        EntityManager em = HibernateUtil.getEntityManager();
        try {
            return em.find(Inventario.class, id);
        } finally {
            em.close();
        }
    }

    public Inventario save(Inventario inventario, Long productoId, Long loteId) {
        EntityManager em = HibernateUtil.getEntityManager();
        try {
            em.getTransaction().begin();
            if (productoId != null) {
                inventario.setProducto(em.getReference(Producto.class, productoId));
            }
            if (loteId != null) {
                inventario.setLote(em.getReference(Lote.class, loteId));
            }
            Inventario result = inventario.getId() == null ? inventario : em.merge(inventario);
            if (inventario.getId() == null) {
                em.persist(inventario);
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
            Inventario i = em.find(Inventario.class, id);
            if (i == null) {
                em.getTransaction().rollback();
                return false;
            }
            em.remove(i);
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
