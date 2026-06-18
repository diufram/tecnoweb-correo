package com.tecnoweb.correo.shared.infra.db.seeders;

import com.tecnoweb.correo.shared.infra.db.HibernateUtil;
import com.tecnoweb.correo.shared.infra.db.models.Propietario;
import jakarta.persistence.EntityManager;

public class PropietarioSeeder {

    private static final boolean[] SEEDED = {false};

    public static void seedIfEmpty() {
        if (SEEDED[0]) {
            return;
        }
        synchronized (PropietarioSeeder.class) {
            if (SEEDED[0]) {
                return;
            }

            EntityManager em = HibernateUtil.getEntityManager();
            try {
                Long count = em.createQuery("SELECT COUNT(p) FROM Propietario p", Long.class).getSingleResult();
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

        Propietario propietario = new Propietario();
        propietario.setName("Matias Franco Ramos Limachi");
        propietario.setEmail("diufram007@gmail.com");
        propietario.setCiNit("100000001");
        propietario.setDireccion("Av. SanaMed Central 123");
        propietario.setTelefono("+591 70000001");
        propietario.setLogin("matias.admin");
        propietario.setPassword("admin123");
        em.persist(propietario);

        em.getTransaction().commit();
    }
}
