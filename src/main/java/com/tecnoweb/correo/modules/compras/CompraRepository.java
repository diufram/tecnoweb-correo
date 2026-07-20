package com.tecnoweb.correo.modules.compras;

import com.tecnoweb.correo.shared.infra.db.HibernateUtil;
import com.tecnoweb.correo.shared.infra.db.models.Compra;
import com.tecnoweb.correo.shared.infra.db.models.DetalleCompra;
import com.tecnoweb.correo.shared.infra.db.models.Producto;
import com.tecnoweb.correo.shared.infra.db.models.Propietario;
import com.tecnoweb.correo.shared.infra.db.models.Proveedor;
import jakarta.persistence.EntityManager;
import java.util.List;

public class CompraRepository {

    public Compra registrarSolicitud(Compra compra) {
        EntityManager em = HibernateUtil.getEntityManager();
        try {
            em.getTransaction().begin();
            compra.setPropietarioCompra(em.getReference(Propietario.class, compra.getPropietarioCompra().getId()));
            compra.setProveedor(em.getReference(Proveedor.class, compra.getProveedor().getId()));
            for (DetalleCompra detalle : compra.getDetalles()) {
                detalle.setProducto(em.getReference(Producto.class, detalle.getProducto().getId()));
                detalle.setCompra(compra);
            }
            em.persist(compra);
            em.getTransaction().commit();
            return compra;
        } catch (Exception e) {
            if (em.getTransaction().isActive()) {
                em.getTransaction().rollback();
            }
            throw e;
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

    public Proveedor findProveedorByCompraId(Long compraId) {
        if (compraId == null) {
            return null;
        }
        EntityManager em = HibernateUtil.getEntityManager();
        try {
            List<Proveedor> proveedores = em.createQuery(
                    "SELECT c.proveedor FROM Compra c WHERE c.id = :id",
                    Proveedor.class
            ).setParameter("id", compraId).setMaxResults(1).getResultList();
            return proveedores.isEmpty() ? null : proveedores.get(0);
        } finally {
            em.close();
        }
    }

    public Proveedor findProveedorByEmail(String email) {
        if (email == null || email.isBlank()) {
            return null;
        }

        EntityManager em = HibernateUtil.getEntityManager();
        try {
            List<Proveedor> proveedores = em.createQuery(
                    "SELECT p FROM Proveedor p WHERE LOWER(p.email) = LOWER(:email)",
                    Proveedor.class
            ).setParameter("email", email).setMaxResults(1).getResultList();
            return proveedores.isEmpty() ? null : proveedores.get(0);
        } finally {
            em.close();
        }
    }

    public Compra enviarContraOferta(Long compraId, Long proveedorId, Integer cantidad, Double precioUnitario, String observaciones) {
        EntityManager em = HibernateUtil.getEntityManager();
        try {
            em.getTransaction().begin();
            List<Compra> compras = em.createQuery(
                    "SELECT DISTINCT c FROM Compra c "
                            + "JOIN FETCH c.proveedor "
                            + "LEFT JOIN FETCH c.detalles d "
                            + "LEFT JOIN FETCH d.producto "
                            + "WHERE c.id = :id",
                    Compra.class
            ).setParameter("id", compraId).getResultList();

            if (compras.isEmpty()) {
                em.getTransaction().rollback();
                return null;
            }

            Compra compra = compras.get(0);
            if (!compra.getProveedor().getId().equals(proveedorId)) {
                throw new IllegalStateException("La solicitud no pertenece al proveedor remitente");
            }
            if (!"SOLICITUD".equalsIgnoreCase(compra.getEstado())) {
                throw new IllegalStateException("La compra no esta en estado SOLICITUD");
            }
            if (compra.getDetalles().isEmpty()) {
                throw new IllegalStateException("La solicitud no tiene detalle de compra");
            }

            DetalleCompra detalle = compra.getDetalles().get(0);
            if (cantidad != null) {
                detalle.setCantidad(cantidad);
            }
            if (precioUnitario != null) {
                detalle.setPrecioUnitario(precioUnitario);
            }
            detalle.setSubtotal(detalle.getCantidad() * detalle.getPrecioUnitario());
            compra.setMontoTotal(detalle.getSubtotal());
            compra.setEstado("CONTRA_OFERTA");
            if (observaciones != null && !observaciones.isBlank()) {
                compra.setObservaciones(observaciones);
            }

            em.getTransaction().commit();
            return compra;
        } catch (Exception e) {
            if (em.getTransaction().isActive()) {
                em.getTransaction().rollback();
            }
            throw e;
        } finally {
            em.close();
        }
    }

    public Compra cambiarEstado(Long compraId, Long proveedorId, String estado) {
        EntityManager em = HibernateUtil.getEntityManager();
        try {
            em.getTransaction().begin();
            List<Compra> compras = em.createQuery(
                    "SELECT DISTINCT c FROM Compra c "
                            + "JOIN FETCH c.proveedor "
                            + "LEFT JOIN FETCH c.detalles d "
                            + "LEFT JOIN FETCH d.producto "
                            + "WHERE c.id = :id",
                    Compra.class
            ).setParameter("id", compraId).getResultList();

            if (compras.isEmpty()) {
                em.getTransaction().rollback();
                return null;
            }

            Compra compra = compras.get(0);
            if (!compra.getProveedor().getId().equals(proveedorId)) {
                throw new IllegalStateException("La solicitud no pertenece al proveedor remitente");
            }
            if (!"SOLICITUD".equalsIgnoreCase(compra.getEstado()) && !"CONTRA_OFERTA".equalsIgnoreCase(compra.getEstado())) {
                throw new IllegalStateException("La compra no esta en un estado aprobable");
            }

            compra.setEstado(estado);
            em.getTransaction().commit();
            return compra;
        } catch (Exception e) {
            if (em.getTransaction().isActive()) {
                em.getTransaction().rollback();
            }
            throw e;
        } finally {
            em.close();
        }
    }

    public Proveedor findProveedorById(Long id) {
        EntityManager em = HibernateUtil.getEntityManager();
        try {
            return em.find(Proveedor.class, id);
        } finally {
            em.close();
        }
    }

    public Producto findProductoById(Long id) {
        EntityManager em = HibernateUtil.getEntityManager();
        try {
            return em.find(Producto.class, id);
        } finally {
            em.close();
        }
    }

    public List<Compra> findAllCompras(Long id) {
        EntityManager em = HibernateUtil.getEntityManager();
        try {
            String query = "SELECT DISTINCT c FROM Compra c "
                    + "JOIN FETCH c.proveedor "
                    + "LEFT JOIN FETCH c.detalles d "
                    + "LEFT JOIN FETCH d.producto p ";
            if (id != null) {
                query += "WHERE c.id = :id ";
            }
            query += "ORDER BY c.id DESC";
            var q = em.createQuery(query, Compra.class);
            if (id != null) {
                q.setParameter("id", id);
            }
            return q.getResultList();
        } finally {
            em.close();
        }
    }
}
