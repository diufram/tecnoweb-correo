package com.tecnoweb.correo.shared.infra.db.seeders;

import com.tecnoweb.correo.shared.infra.db.HibernateUtil;
import com.tecnoweb.correo.shared.infra.db.models.Compra;
import com.tecnoweb.correo.shared.infra.db.models.DetalleCompra;
import com.tecnoweb.correo.shared.infra.db.models.Producto;
import com.tecnoweb.correo.shared.infra.db.models.Propietario;
import com.tecnoweb.correo.shared.infra.db.models.Proveedor;
import jakarta.persistence.EntityManager;
import java.time.LocalDate;
import java.util.List;

public class CompraSeeder {

    private static final boolean[] SEEDED = {false};

    public static void seedIfEmpty() {
        if (SEEDED[0]) {
            return;
        }
        synchronized (CompraSeeder.class) {
            if (SEEDED[0]) {
                return;
            }

            EntityManager em = HibernateUtil.getEntityManager();
            try {
                Long count = em.createQuery("SELECT COUNT(c) FROM Compra c", Long.class).getSingleResult();
                if (count == 0) {
                    seed(em);
                }
                SEEDED[0] = true;
            } finally {
                em.close();
            }
        }
    }

    private static void seed(EntityManager em) {
        em.getTransaction().begin();

        List<Propietario> propietarios = em.createQuery("SELECT p FROM Propietario p ORDER BY p.id ASC", Propietario.class)
                .setMaxResults(1)
                .getResultList();
        List<Proveedor> proveedores = em.createQuery("SELECT p FROM Proveedor p ORDER BY p.id ASC", Proveedor.class)
                .getResultList();
        List<Producto> productos = em.createQuery("SELECT p FROM Producto p ORDER BY p.id ASC", Producto.class)
                .getResultList();

        if (propietarios.isEmpty() || proveedores.isEmpty() || productos.isEmpty()) {
            em.getTransaction().rollback();
            return;
        }

        Propietario propietario = propietarios.get(0);
        crearCompra(em, "SOLICITUD", LocalDate.now().minusDays(3), "Solicitud inicial de reposicion", propietario,
                proveedores.get(0), productos.get(0), 50, 4.80);
        crearCompra(em, "CONTRA_OFERTA", LocalDate.now().minusDays(2), "Proveedor envio contra oferta", propietario,
                proveedores.get(Math.min(1, proveedores.size() - 1)), productos.get(Math.min(1, productos.size() - 1)), 35, 7.90);
        crearCompra(em, "APROBADO", LocalDate.now().minusDays(10), "Compra aprobada para inventario", propietario,
                proveedores.get(Math.min(2, proveedores.size() - 1)), productos.get(Math.min(2, productos.size() - 1)), 80, 11.50);
        crearCompra(em, "RECHAZADO", LocalDate.now().minusDays(7), "Precio fuera del presupuesto", propietario,
                proveedores.get(0), productos.get(Math.min(3, productos.size() - 1)), 25, 6.20);

        em.getTransaction().commit();
    }

    private static void crearCompra(EntityManager em, String estado, LocalDate fecha, String observaciones,
            Propietario propietario, Proveedor proveedor, Producto producto, int cantidad, double precioUnitario) {
        Compra compra = new Compra();
        compra.setEstado(estado);
        compra.setFechaEmision(fecha);
        compra.setObservaciones(observaciones);
        compra.setMontoTotal(cantidad * precioUnitario);
        compra.setPropietarioCompra(propietario);
        compra.setProveedor(proveedor);

        DetalleCompra detalle = new DetalleCompra();
        detalle.setCompra(compra);
        detalle.setProducto(producto);
        detalle.setCantidad(cantidad);
        detalle.setPrecioUnitario(precioUnitario);
        detalle.setSubtotal(cantidad * precioUnitario);
        compra.getDetalles().add(detalle);

        em.persist(compra);
    }
}
