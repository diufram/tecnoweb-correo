package com.tecnoweb.correo.modules.productos;

import com.tecnoweb.correo.shared.infra.db.HibernateUtil;
import com.tecnoweb.correo.shared.infra.db.models.Producto;
import jakarta.persistence.EntityManager;
import java.time.LocalDateTime;
import java.util.List;

public class ProductoRepository {

    public List<Producto> listarProductos() {
        EntityManager em = HibernateUtil.getEntityManager();
        try {
            return em.createQuery("SELECT p FROM Producto p", Producto.class).getResultList();
        } finally {
            em.close();
        }
    }

    public boolean validarNombre(String nombre) {
        if (nombre == null || nombre.isBlank()) {
            return false;
        }

        EntityManager em = HibernateUtil.getEntityManager();
        try {
            Long count = em.createQuery(
                    "SELECT COUNT(p) FROM Producto p WHERE LOWER(p.nombreComercial) = LOWER(:nombre)",
                    Long.class
            ).setParameter("nombre", nombre).getSingleResult();
            return count == 0;
        } finally {
            em.close();
        }
    }

    public boolean validarNombre(String nombre, Long idActual) {
        if (nombre == null || nombre.isBlank()) {
            return false;
        }

        EntityManager em = HibernateUtil.getEntityManager();
        try {
            Long count = em.createQuery(
                    "SELECT COUNT(p) FROM Producto p WHERE LOWER(p.nombreComercial) = LOWER(:nombre) AND p.id <> :idActual",
                    Long.class
            ).setParameter("nombre", nombre)
                    .setParameter("idActual", idActual)
                    .getSingleResult();
            return count == 0;
        } finally {
            em.close();
        }
    }

    public Producto findById(Long id) {
        EntityManager em = HibernateUtil.getEntityManager();
        try {
            return em.find(Producto.class, id);
        } finally {
            em.close();
        }
    }

    public Producto crear(Producto producto) {
        EntityManager em = HibernateUtil.getEntityManager();
        try {
            em.getTransaction().begin();
            em.persist(producto);
            em.getTransaction().commit();
            return producto;
        } catch (Exception e) {
            if (em.getTransaction().isActive()) {
                em.getTransaction().rollback();
            }
            throw e;
        } finally {
            em.close();
        }
    }

    public Producto modificar(Producto producto) {
        EntityManager em = HibernateUtil.getEntityManager();
        try {
            em.getTransaction().begin();
            Producto updated = em.merge(producto);
            em.getTransaction().commit();
            return updated;
        } catch (Exception e) {
            if (em.getTransaction().isActive()) {
                em.getTransaction().rollback();
            }
            throw e;
        } finally {
            em.close();
        }
    }

    public boolean desactivar(Long id) {
        EntityManager em = HibernateUtil.getEntityManager();
        try {
            em.getTransaction().begin();
            Producto producto = em.find(Producto.class, id);
            if (producto == null) {
                em.getTransaction().rollback();
                return false;
            }
            producto.setDeletedAt(LocalDateTime.now());
            em.merge(producto);
            em.getTransaction().commit();
            return true;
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
