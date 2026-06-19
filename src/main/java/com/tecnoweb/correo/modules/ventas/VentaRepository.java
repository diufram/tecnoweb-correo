package com.tecnoweb.correo.modules.ventas;

import com.tecnoweb.correo.shared.infra.db.HibernateUtil;
import com.tecnoweb.correo.shared.infra.db.models.Cliente;
import com.tecnoweb.correo.shared.infra.db.models.Inventario;
import com.tecnoweb.correo.shared.infra.db.models.PlanPago;
import com.tecnoweb.correo.shared.infra.db.models.Propietario;
import com.tecnoweb.correo.shared.infra.db.models.Venta;
import com.tecnoweb.correo.shared.infra.db.models.VentaDetalle;
import jakarta.persistence.EntityManager;
import java.util.List;
import org.hibernate.Hibernate;

public class VentaRepository {

    public Cliente findClienteByEmail(String email) {
        if (email == null || email.isBlank()) {
            return null;
        }
        EntityManager em = HibernateUtil.getEntityManager();
        try {
            List<Cliente> clientes = em.createQuery(
                    "SELECT c FROM Cliente c WHERE LOWER(c.email) = LOWER(:email)",
                    Cliente.class
            ).setParameter("email", email).setMaxResults(1).getResultList();
            return clientes.isEmpty() ? null : clientes.get(0);
        } finally {
            em.close();
        }
    }

    public Cliente findClienteById(Long id) {
        if (id == null) {
            return null;
        }
        EntityManager em = HibernateUtil.getEntityManager();
        try {
            return em.find(Cliente.class, id);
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

    public Cliente findPrimerCliente() {
        EntityManager em = HibernateUtil.getEntityManager();
        try {
            List<Cliente> clientes = em.createQuery(
                    "SELECT c FROM Cliente c ORDER BY c.id ASC",
                    Cliente.class
            ).setMaxResults(1).getResultList();
            return clientes.isEmpty() ? null : clientes.get(0);
        } finally {
            em.close();
        }
    }

    public List<Venta> listarVentas() {
        EntityManager em = HibernateUtil.getEntityManager();
        try {
            List<Venta> ventas = em.createQuery(
                    "SELECT v FROM Venta v "
                            + "JOIN FETCH v.cliente c "
                            + "JOIN FETCH v.propietarioVenta p "
                            + "ORDER BY v.id DESC",
                    Venta.class
            ).getResultList();

            for (Venta venta : ventas) {
                Hibernate.initialize(venta.getDetalles());
                Hibernate.initialize(venta.getPlanPago());
                if (venta.getPlanPago() != null) {
                    Hibernate.initialize(venta.getPlanPago().getCuotas());
                }
            }

            return ventas;
        } finally {
            em.close();
        }
    }

    public Venta crearTransaccion(Venta venta, PlanPago planPago) {
        EntityManager em = HibernateUtil.getEntityManager();
        try {
            em.getTransaction().begin();

            venta.setCliente(em.getReference(Cliente.class, venta.getCliente().getId()));
            venta.setPropietarioVenta(em.getReference(Propietario.class, venta.getPropietarioVenta().getId()));

            for (VentaDetalle detalle : venta.getDetalles()) {
                detalle.setVenta(venta);
                detalle.setInventario(em.getReference(Inventario.class, detalle.getInventario().getId()));
            }

            em.persist(venta);

            if (planPago != null) {
                planPago.setVenta(venta);
                em.persist(planPago);
            }

            em.getTransaction().commit();
            return venta;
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
