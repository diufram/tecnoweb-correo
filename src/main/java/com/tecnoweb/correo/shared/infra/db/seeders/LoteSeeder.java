package com.tecnoweb.correo.shared.infra.db.seeders;

import com.tecnoweb.correo.shared.infra.db.HibernateUtil;
import com.tecnoweb.correo.shared.infra.db.models.Lote;
import jakarta.persistence.EntityManager;
import java.time.LocalDate;

public class LoteSeeder {

    private static final boolean[] SEEDED = {false};

    public static void seedIfEmpty() {
        if (SEEDED[0]) return;
        synchronized (LoteSeeder.class) {
            if (SEEDED[0]) return;

            EntityManager em = HibernateUtil.getEntityManager();
            try {
                Long count = em.createQuery("SELECT COUNT(l) FROM Lote l", Long.class).getSingleResult();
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

        Lote l1 = new Lote();
        l1.setCodigoLote("LOTE-001");
        l1.setFechaIngreso(LocalDate.now());
        l1.setFechaVencimiento(LocalDate.now().plusYears(2));
        em.persist(l1);

        Lote l2 = new Lote();
        l2.setCodigoLote("LOTE-002");
        l2.setFechaIngreso(LocalDate.now());
        l2.setFechaVencimiento(LocalDate.now().plusYears(1));
        em.persist(l2);

        Lote l3 = new Lote();
        l3.setCodigoLote("LOTE-003");
        l3.setFechaIngreso(LocalDate.now());
        l3.setFechaVencimiento(LocalDate.now().plusMonths(18));
        em.persist(l3);

        Lote l4 = new Lote();
        l4.setCodigoLote("LOTE-004");
        l4.setFechaIngreso(LocalDate.now());
        l4.setFechaVencimiento(LocalDate.now().plusMonths(6));
        em.persist(l4);

        Lote l5 = new Lote();
        l5.setCodigoLote("LOTE-005");
        l5.setFechaIngreso(LocalDate.now());
        l5.setFechaVencimiento(LocalDate.now().plusYears(3));
        em.persist(l5);

        Lote l6 = new Lote();
        l6.setCodigoLote("LOTE-006");
        l6.setFechaIngreso(LocalDate.now());
        l6.setFechaVencimiento(LocalDate.now().plusDays(20));
        em.persist(l6);

        Lote l7 = new Lote();
        l7.setCodigoLote("LOTE-007");
        l7.setFechaIngreso(LocalDate.now());
        l7.setFechaVencimiento(LocalDate.now().plusDays(45));
        em.persist(l7);

        em.getTransaction().commit();
    }
}
