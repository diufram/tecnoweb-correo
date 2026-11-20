package com.tecnoweb.correo.shared.infra.db.seeders;

import com.tecnoweb.correo.shared.infra.db.HibernateUtil;
import com.tecnoweb.correo.shared.infra.db.models.Role;
import com.tecnoweb.correo.shared.infra.db.models.User;
import com.tecnoweb.correo.shared.infra.logging.AppLogger;

import io.github.cdimascio.dotenv.Dotenv;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityTransaction;

/**
 * Seeds the initial {@code DIRECTOR} and a test {@code ESTUDIANTE} user in table {@code usuario}.
 */
public final class UserSeeder {

    private static final String LOG_SOURCE = "SEED_USER";
    private static final String DEFAULT_ADMIN_EMAIL = "erickaricari@gmail.com";
    private static final String STUDENT_EMAIL = "diufram007@gmail.com";

    private UserSeeder() {
    }

    public static void seedIfEmpty() {
        EntityManager em = HibernateUtil.getEntityManager();
        EntityTransaction tx = em.getTransaction();

        try {
            tx.begin();
            seedUserIfMissing(em, resolveAdminEmail(), "DIRECTOR", "Admin", "Director", Boolean.TRUE);
            seedUserIfMissing(em, STUDENT_EMAIL, "ESTUDIANTE", "Matias", "Franco", Boolean.FALSE);
            seedUserIfMissing(em, "rupertodelgado05@gmail.com", "DOCENTE", "Ruperto", "Delgado", Boolean.FALSE);
            tx.commit();
        } catch (RuntimeException ex) {
            if (tx.isActive()) {
                tx.rollback();
            }
            throw ex;
        } finally {
            em.close();
        }
    }

    private static void seedUserIfMissing(
            EntityManager em, String email, String roleName, String name, String lastName, Boolean session) {
        Long existingCount = em.createQuery(
                "SELECT COUNT(u) FROM User u WHERE LOWER(u.email) = LOWER(:email)",
                Long.class)
                .setParameter("email", email)
                .getSingleResult();

        if (existingCount != null && existingCount > 0L) {
            AppLogger.info(LOG_SOURCE, roleName + " user already exists: " + email);
            return;
        }

        Role role = em.createQuery(
                "SELECT r FROM Role r WHERE UPPER(r.name) = :roleName",
                Role.class)
                .setParameter("roleName", roleName)
                .setMaxResults(1)
                .getResultStream()
                .findFirst()
                .orElseThrow(() -> new IllegalStateException(
                        "Required role " + roleName + " not found. Run RoleSeeder first."));

        User user = new User();
        user.setRole(role);
        user.setName(name);
        user.setLastName(lastName);
        user.setEmail(email);
        user.setPassword(null);
        user.setSession(session);
        user.setActive(Boolean.TRUE);

        em.persist(user);
        AppLogger.success(LOG_SOURCE, "Seeded " + roleName + " user: " + email);
    }

    static String resolveAdminEmail() {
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
