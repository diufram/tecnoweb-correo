package com.tecnoweb.correo.shared.infra.db.seeders;

import com.tecnoweb.correo.shared.infra.db.HibernateUtil;
import com.tecnoweb.correo.shared.infra.db.models.Producto;
import jakarta.persistence.EntityManager;

public class ProductoSeeder {

    private static final boolean[] SEEDED = {false};

    public static void seedIfEmpty() {
        if (SEEDED[0]) return;
        synchronized (ProductoSeeder.class) {
            if (SEEDED[0]) return;

            EntityManager em = HibernateUtil.getEntityManager();
            try {
                Long count = em.createQuery("SELECT COUNT(p) FROM Producto p", Long.class).getSingleResult();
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

        Producto p1 = new Producto();
        p1.setNombreComercial("Paracetamol 500mg");
        p1.setStockActual(100);
        em.persist(p1);

        Producto p2 = new Producto();
        p2.setNombreComercial("Ibuprofeno 400mg");
        p2.setStockActual(100);
        em.persist(p2);

        Producto p3 = new Producto();
        p3.setNombreComercial("Amoxicilina 250mg");
        p3.setStockActual(100);
        em.persist(p3);

        Producto p4 = new Producto();
        p4.setNombreComercial("Vitamina C 1000mg");
        p4.setStockActual(100);
        em.persist(p4);

        Producto p5 = new Producto();
        p5.setNombreComercial("Aspirina 500mg");
        p5.setStockActual(100);
        em.persist(p5);

        Producto p6 = new Producto();
        p6.setNombreComercial("Suero Oral 500ml");
        p6.setStockActual(100);
        em.persist(p6);

        Producto p7 = new Producto();
        p7.setNombreComercial("Omeprazol 20mg");
        p7.setStockActual(100);
        em.persist(p7);

        em.getTransaction().commit();
    }
}
