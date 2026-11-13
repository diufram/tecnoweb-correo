package com.tecnoweb.correo.shared.infra.db.seeders;

import com.tecnoweb.correo.shared.infra.db.HibernateUtil;
import com.tecnoweb.correo.shared.infra.db.models.Role;
import com.tecnoweb.correo.shared.infra.logging.AppLogger;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityTransaction;
import java.util.List;

/**
 * Seeds the base system roles in table {@code rol} if they do not exist yet.
 */
public final class RoleSeeder {

    private static final String LOG_SOURCE = "SEED_ROLE";

    private record RoleDefinition(String name, String description, boolean internal) {
    }

    private static final List<RoleDefinition> DEFAULT_ROLES = List.of(
            new RoleDefinition("DIRECTOR", "Director con acceso total de gestion y configuracion del sistema", true),
            new RoleDefinition("TECNICO", "Tecnico interno encargado de atender y resolver tickets", true),
            new RoleDefinition("DOCENTE", "Docente solicitante de soporte tecnico", false),
            new RoleDefinition("ESTUDIANTE", "Estudiante solicitante de soporte tecnico", false),
            new RoleDefinition("VISITANTE", "Usuario visitante externo", false)
    );

    private RoleSeeder() {
    }

    public static void seedIfEmpty() {
        EntityManager em = HibernateUtil.getEntityManager();
        EntityTransaction tx = em.getTransaction();
        int created = 0;

        try {
            tx.begin();
            for (RoleDefinition def : DEFAULT_ROLES) {
                Long existingCount = em.createQuery(
                                "SELECT COUNT(r) FROM Role r WHERE UPPER(r.name) = UPPER(:name)",
                                Long.class)
                        .setParameter("name", def.name())
                        .getSingleResult();

                if (existingCount == null || existingCount == 0L) {
                    Role role = new Role();
                    role.setName(def.name());
                    role.setDescription(def.description());
                    role.setInternal(def.internal());
                    em.persist(role);
                    created++;
                }
            }
            tx.commit();
            AppLogger.info(LOG_SOURCE, "Roles verified. New roles inserted: " + created);
        } catch (RuntimeException ex) {
            if (tx.isActive()) {
                tx.rollback();
            }
            throw ex;
        } finally {
            em.close();
        }
    }
}

