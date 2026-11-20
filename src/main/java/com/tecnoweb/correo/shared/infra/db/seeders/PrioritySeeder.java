package com.tecnoweb.correo.shared.infra.db.seeders;

import com.tecnoweb.correo.shared.infra.db.HibernateUtil;
import com.tecnoweb.correo.shared.infra.db.models.Priority;
import com.tecnoweb.correo.shared.infra.logging.AppLogger;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityTransaction;
import java.util.List;

/**
 * Seeds Jira-style support ticket priorities in table {@code prioridad}
 * if they do not exist yet.
 */
public final class PrioritySeeder {

    private static final String LOG_SOURCE = "SEED_PRIORITY";

    private record PriorityDefinition(String name, String code, int weightLevel, int slaResolutionHours) {
    }

    private static final List<PriorityDefinition> DEFAULT_PRIORITIES = List.of(
            new PriorityDefinition("Mas Alta", "HIGHEST", 1, 2),
            new PriorityDefinition("Alta", "HIGH", 2, 8),
            new PriorityDefinition("Media", "MEDIUM", 3, 24),
            new PriorityDefinition("Baja", "LOW", 4, 48),
            new PriorityDefinition("Mas Baja", "LOWEST", 5, 72)
    );

    private PrioritySeeder() {
    }

    public static void seedIfEmpty() {
        EntityManager em = HibernateUtil.getEntityManager();
        EntityTransaction tx = em.getTransaction();
        int created = 0;

        try {
            tx.begin();
            for (PriorityDefinition def : DEFAULT_PRIORITIES) {
                Long existingCount = em.createQuery(
                                "SELECT COUNT(p) FROM Priority p WHERE LOWER(p.code) = LOWER(:code)",
                                Long.class)
                        .setParameter("code", def.code())
                        .getSingleResult();

                if (existingCount == null || existingCount == 0L) {
                    Priority priority = new Priority();
                    priority.setName(def.name());
                    priority.setCode(def.code());
                    priority.setWeightLevel(def.weightLevel());
                    priority.setSlaResolutionHours(def.slaResolutionHours());
                    priority.setActive(Boolean.TRUE);
                    em.persist(priority);
                    created++;
                }
            }
            tx.commit();
            AppLogger.info(LOG_SOURCE, "Priorities verified. New priorities inserted: " + created);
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
