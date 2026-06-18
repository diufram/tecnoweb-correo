package com.tecnoweb.correo.shared.infra.db.seeders;

import com.tecnoweb.correo.shared.infra.db.HibernateUtil;
import com.tecnoweb.correo.shared.infra.db.models.Proveedor;
import jakarta.persistence.EntityManager;

public class ProveedorSeeder {

    private static final boolean[] SEEDED = { false };

    public static void seedIfEmpty() {
        if (SEEDED[0]) {
            return;
        }
        synchronized (ProveedorSeeder.class) {
            if (SEEDED[0]) {
                return;
            }

            EntityManager em = HibernateUtil.getEntityManager();
            try {
                Long count = em.createQuery("SELECT COUNT(p) FROM Proveedor p", Long.class).getSingleResult();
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

        Proveedor p1 = crearProveedor(
                "Distribuidora FarmaBol",
                "roberthuarachi27@gmail.com",
                "200000001",
                "Av. Industrial 100",
                "+591 71000001",
                "FarmaBol SRL");
        em.persist(p1);

        Proveedor p2 = crearProveedor(
                "Laboratorios Vida",
                "proveedor.vida@sanamed.com",
                "200000002",
                "Calle Salud 220",
                "+591 71000002",
                "Laboratorios Vida SA");
        em.persist(p2);

        Proveedor p3 = crearProveedor(
                "Importadora MedPlus",
                "proveedor.medplus@sanamed.com",
                "200000003",
                "Av. Comercio 450",
                "+591 71000003",
                "MedPlus Importaciones");
        em.persist(p3);

        em.getTransaction().commit();
    }

    private static Proveedor crearProveedor(String name, String email, String ciNit, String direccion, String telefono,
            String empresa) {
        Proveedor proveedor = new Proveedor();
        proveedor.setName(name);
        proveedor.setEmail(email);
        proveedor.setCiNit(ciNit);
        proveedor.setDireccion(direccion);
        proveedor.setTelefono(telefono);
        proveedor.setEmpresa(empresa);
        return proveedor;
    }
}
