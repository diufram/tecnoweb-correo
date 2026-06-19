package com.tecnoweb.correo.shared.infra.db.seeders;

import com.tecnoweb.correo.shared.infra.db.HibernateUtil;
import com.tecnoweb.correo.shared.infra.db.models.Inventario;
import com.tecnoweb.correo.shared.infra.db.models.Lote;
import com.tecnoweb.correo.shared.infra.db.models.Producto;
import jakarta.persistence.EntityManager;
import jakarta.persistence.Query;
import java.util.List;

public class InventarioSeeder {

    private static final boolean[] SEEDED = {false};

    public static void seedIfEmpty() {
        if (SEEDED[0]) return;
        synchronized (InventarioSeeder.class) {
            if (SEEDED[0]) return;

            EntityManager em = HibernateUtil.getEntityManager();
            try {
                Long count = em.createQuery("SELECT COUNT(i) FROM Inventario i", Long.class).getSingleResult();
                if (count == 0) {
                    seed(em);
                    SEEDED[0] = true;
                }
            } finally {
                em.close();
            }
        }
    }

    private static void seed(EntityManager em) {
        em.getTransaction().begin();

        List<Producto> productos = em.createQuery("SELECT p FROM Producto p", Producto.class).getResultList();
        List<Lote> lotes = em.createQuery("SELECT l FROM Lote l", Lote.class).getResultList();

        if (productos.isEmpty() || lotes.isEmpty()) {
            em.getTransaction().rollback();
            return;
        }

        Inventario i1 = new Inventario();
        i1.setProducto(productos.get(0));
        i1.setLote(lotes.get(0));
        i1.setCantidadDisponible(100);
        i1.setCostoUnitarioLote(0.10);
        em.persist(i1);

        Inventario i2 = new Inventario();
        i2.setProducto(productos.get(1));
        i2.setLote(lotes.get(1));
        i2.setCantidadDisponible(100);
        i2.setCostoUnitarioLote(0.10);
        em.persist(i2);

        Inventario i3 = new Inventario();
        i3.setProducto(productos.get(2));
        i3.setLote(lotes.get(2));
        i3.setCantidadDisponible(100);
        i3.setCostoUnitarioLote(0.10);
        em.persist(i3);

        Inventario i4 = new Inventario();
        i4.setProducto(productos.get(3));
        i4.setLote(lotes.get(3));
        i4.setCantidadDisponible(100);
        i4.setCostoUnitarioLote(0.10);
        em.persist(i4);

        Inventario i5 = new Inventario();
        i5.setProducto(productos.get(4));
        i5.setLote(lotes.get(4));
        i5.setCantidadDisponible(100);
        i5.setCostoUnitarioLote(0.10);
        em.persist(i5);

        if (productos.size() > 5 && lotes.size() > 5) {
            Inventario i6 = new Inventario();
            i6.setProducto(productos.get(5));
            i6.setLote(lotes.get(5));
            i6.setCantidadDisponible(100);
            i6.setCostoUnitarioLote(0.10);
            em.persist(i6);
        }

        if (productos.size() > 6 && lotes.size() > 6) {
            Inventario i7 = new Inventario();
            i7.setProducto(productos.get(6));
            i7.setLote(lotes.get(6));
            i7.setCantidadDisponible(100);
            i7.setCostoUnitarioLote(0.10);
            em.persist(i7);
        }

        em.getTransaction().commit();
    }
}
