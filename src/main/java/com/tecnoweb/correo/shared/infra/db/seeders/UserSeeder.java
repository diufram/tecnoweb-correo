package com.tecnoweb.correo.shared.infra.db.seeders;

import com.tecnoweb.correo.shared.infra.db.HibernateUtil;
import com.tecnoweb.correo.shared.infra.db.models.Role;
import com.tecnoweb.correo.shared.infra.db.models.User;
import com.tecnoweb.correo.shared.infra.logging.AppLogger;
import io.github.cdimascio.dotenv.Dotenv;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityTransaction;

/**
 * Seeds the initial authorized {@code DIRECTOR} user in table {@code usuario}.
 */
public final class UserSeeder {

    private static final String LOG_SOURCE = "SEED_USER";
    private static final String DEFAULT_ADMIN_EMAIL = "erickaricari@gmail.com";

    private UserSeeder() {
    }

    public static void seedIfEmpty() {
        String adminEmail = resolveAdminEmail();
        EntityManager em = HibernateUtil.getEntityManager();
        EntityTransaction tx = em.getTransaction();

        try {
            tx.begin();

            Long existingCount = em.createQuery(
                    "SELECT COUNT(u) FROM User u WHERE LOWER(u.email) = LOWER(:email)",
                    Long.class)
                    .setParameter("email", adminEmail)
                    .getSingleResult();

            if (existingCount != null && existingCount > 0L) {
                tx.commit();
                AppLogger.info(LOG_SOURCE, "Admin user already exists: " + adminEmail);
                return;
            }

            Role directorRole = em.createQuery(
                    "SELECT r FROM Role r WHERE UPPER(r.name) = 'DIRECTOR'",
                    Role.class)
                    .setMaxResults(1)
                    .getResultStream()
                    .findFirst()
                    .orElseThrow(() -> new IllegalStateException(
                            "Required role DIRECTOR not found. Run RoleSeeder first."));

            User admin = new User();
            admin.setRole(directorRole);
            admin.setName("Admin");
            admin.setLastName("Director");
            admin.setEmail(adminEmail);
            admin.setPassword(null);
            admin.setSession(Boolean.TRUE);
            admin.setActive(Boolean.TRUE);

            em.persist(admin);
            tx.commit();
            AppLogger.success(LOG_SOURCE, "Seeded DIRECTOR user: " + adminEmail);
        } catch (RuntimeException ex) {
            if (tx.isActive()) {
                tx.rollback();
            }
            throw ex;
        } finally {
            em.close();
        }
    }

    private static String resolveAdminEmail() {
        String fromEnv = System.getenv("SEED_ADMIN_EMAIL");
        if (fromEnv != null && !fromEnv.isBlank()) {
            return fromEnv.trim();
        }
        Dotenv dotenv = Dotenv.configure().ignoreIfMissing().load();
        String fromDotenv = dotenv.get("SEED_ADMIN_EMAIL");
        if (fromDotenv != null && !fromDotenv.isBlank()) {
            return fromDotenv.trim();
        }
        return DEFAULT_ADMIN_EMAIL;
    }
}
