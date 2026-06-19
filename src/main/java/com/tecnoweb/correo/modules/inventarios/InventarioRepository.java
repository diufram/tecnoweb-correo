package com.tecnoweb.correo.modules.inventarios;

import com.tecnoweb.correo.shared.infra.db.HibernateUtil;
import com.tecnoweb.correo.shared.infra.db.models.Compra;
import com.tecnoweb.correo.shared.infra.db.models.Inventario;
import com.tecnoweb.correo.shared.infra.db.models.Producto;
import com.tecnoweb.correo.shared.infra.db.models.Propietario;
import jakarta.persistence.EntityManager;
import java.util.List;

public class InventarioRepository {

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

    public List<Compra> buscarPorEstados(List<String> estados) {
        EntityManager em = HibernateUtil.getEntityManager();
        try {
            return em.createQuery(
                    "SELECT DISTINCT c FROM Compra c "
                            + "JOIN FETCH c.proveedor "
                            + "LEFT JOIN FETCH c.propietarioCompra "
                            + "LEFT JOIN FETCH c.detalles d "
                            + "LEFT JOIN FETCH d.producto "
                            + "WHERE c.estado IN (:estados)",
                    Compra.class
            ).setParameter("estados", estados).getResultList();
        } finally {
            em.close();
        }
    }

    public List<Inventario> findByProductoIdOrderByFechaVencimiento(Long productoId) {
        EntityManager em = HibernateUtil.getEntityManager();
        try {
            return em.createQuery(
                    "SELECT i FROM Inventario i "
                            + "JOIN FETCH i.lote l "
                            + "JOIN FETCH i.producto p "
                            + "WHERE i.producto.id = :productoId AND i.cantidadDisponible > 0 "
                            + "ORDER BY l.fechaVencimiento ASC",
                    Inventario.class
            ).setParameter("productoId", productoId).getResultList();
        } finally {
            em.close();
        }
    }

    public boolean consultarStock(Long productoId, Integer cantidad) {
        if (productoId == null || cantidad == null || cantidad <= 0) {
            return false;
        }
        EntityManager em = HibernateUtil.getEntityManager();
        try {
            List<Inventario> inventarios = em.createQuery(
                    "SELECT i FROM Inventario i WHERE i.producto.id = :productoId AND i.cantidadDisponible > 0",
                    Inventario.class
            ).setParameter("productoId", productoId).getResultList();
            int disponible = inventarios.stream().mapToInt(Inventario::getCantidadDisponible).sum();
            return disponible >= cantidad;
        } finally {
            em.close();
        }
    }

    public boolean reservarStock(Long productoId, Integer cantidad) {
        EntityManager em = HibernateUtil.getEntityManager();
        try {
            em.getTransaction().begin();
            List<Inventario> inventarios = em.createQuery(
                    "SELECT i FROM Inventario i JOIN FETCH i.lote l "
                            + "WHERE i.producto.id = :productoId AND i.cantidadDisponible > 0 "
                            + "ORDER BY l.fechaVencimiento ASC",
                    Inventario.class
            ).setParameter("productoId", productoId).getResultList();

            int restante = cantidad;
            for (Inventario inventario : inventarios) {
                if (restante <= 0) {
                    break;
                }
                int disponible = inventario.getCantidadDisponible();
                int tomar = Math.min(disponible, restante);
                inventario.setCantidadDisponible(disponible - tomar);
                restante -= tomar;
            }

            if (restante > 0) {
                em.getTransaction().rollback();
                return false;
            }

            Producto producto = em.find(Producto.class, productoId);
            if (producto != null) {
                producto.setStockActual(Math.max(0, producto.getStockActual() - cantidad));
            }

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
