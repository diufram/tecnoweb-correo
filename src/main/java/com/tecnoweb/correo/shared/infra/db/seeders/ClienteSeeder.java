package com.tecnoweb.correo.shared.infra.db.seeders;

import com.tecnoweb.correo.shared.infra.db.HibernateUtil;
import com.tecnoweb.correo.shared.infra.db.models.Cliente;
import jakarta.persistence.EntityManager;
import java.util.function.Consumer;

public class ClienteSeeder {

    private static final boolean[] SEEDED = {false};

    public static void seedIfEmpty() {
        if (SEEDED[0]) return;
        synchronized (ClienteSeeder.class) {
            if (SEEDED[0]) return;

            EntityManager em = HibernateUtil.getEntityManager();
            try {
                Long count = em.createQuery("SELECT COUNT(c) FROM Cliente c", Long.class).getSingleResult();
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

       Cliente c1 = new Cliente();
        c1.setName("Juan Perez");
        c1.setEmail("juan.perez@email.com");
        c1.setCiNit("123456789");
        c1.setDireccion("Av. Principal 123");
        c1.setTelefono("+591 70123456");
        c1.setLineaCredito(10000.0);
        c1.setNitFacturacion("123456789");
        c1.setSaldoActual(0.0);
        em.persist(c1);

        Cliente c2 = new Cliente();
        c2.setName("Maria Lopez");
        c2.setEmail("maria.lopez@email.com");
        c2.setCiNit("987654321");
        c2.setDireccion("Calle Secundary 456");
        c2.setTelefono("+591 71234567");
        c2.setLineaCredito(15000.0);
        c2.setNitFacturacion("987654321");
        c2.setSaldoActual(0.0);
        em.persist(c2);

        Cliente c3 = new Cliente();
        c3.setName("Carlos Rodriguez");
        c3.setEmail("carlos.rodriguez@email.com");
        c3.setCiNit("456789123");
        c3.setDireccion("Av. Bolivia 789");
        c3.setTelefono("+591 72345678");
        c3.setLineaCredito(20000.0);
        c3.setNitFacturacion("456789123");
        c3.setSaldoActual(0.0);
        em.persist(c3);

        Cliente c4 = new Cliente();
        c4.setName("Ana Martinez");
        c4.setEmail("ana.martinez@email.com");
        c4.setCiNit("789123456");
        c4.setDireccion("Calle Hoy 012");
        c4.setTelefono("+591 73456789");
        c4.setLineaCredito(8000.0);
        c4.setNitFacturacion("789123456");
        c4.setSaldoActual(0.0);
        em.persist(c4);

        Cliente c5 = new Cliente();
        c5.setName("Luis Hernandez");
        c5.setEmail("luis.hernandez@email.com");
        c5.setCiNit("321654987");
        c5.setDireccion("Av. America 345");
        c5.setTelefono("+591 74567890");
        c5.setLineaCredito(12000.0);
        c5.setNitFacturacion("321654987");
        c5.setSaldoActual(0.0);
        em.persist(c5);

        em.getTransaction().commit();
    }
}