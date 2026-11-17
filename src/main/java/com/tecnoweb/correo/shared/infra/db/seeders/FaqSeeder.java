package com.tecnoweb.correo.shared.infra.db.seeders;

import com.tecnoweb.correo.shared.infra.db.HibernateUtil;
import com.tecnoweb.correo.shared.infra.db.models.Faq;
import com.tecnoweb.correo.shared.infra.db.models.User;
import com.tecnoweb.correo.shared.infra.logging.AppLogger;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityTransaction;
import java.util.List;

/**
 * Seeds predefined frequently asked questions in table {@code faq}.
 */
public final class FaqSeeder {

    private static final String LOG_SOURCE = "SEED_FAQ";

    private record FaqDefinition(String question, String answer) {
    }

    private static final List<FaqDefinition> DEFAULT_FAQS = List.of(
            new FaqDefinition(
                    "Olvide mi contrasena",
                    "Ingresa a la plataforma, pulsa 'Olvide mi contrasena' e ingresa tu correo institucional. "
                            + "Recibiras un enlace para crear una nueva contrasena."),
            new FaqDefinition(
                    "Como cambio mi contrasena",
                    "Ingresa a la plataforma, abre el menu de tu perfil, entra a 'Preferencias' y luego a "
                            + "'Cambiar contrasena'. Ingresa la contrasena actual y la nueva."),
            new FaqDefinition(
                    "Cuando aparecera la materia que recien inscribi",
                    "Despues de inscribirte, la materia puede tardar en sincronizarse con la plataforma. "
                            + "Si pasado un dia habil no la ves, abre un ticket indicando la materia y tu grupo."),
            new FaqDefinition(
                    "Por que mi cuenta esta bloqueada",
                    "Tu cuenta puede bloquearse por varios intentos fallidos de ingreso. Espera unos minutos "
                            + "e intenta de nuevo; si sigue bloqueada, abre un ticket para que un tecnico la revise."),
            new FaqDefinition(
                    "No me llega el correo para recuperar mi contrasena",
                    "Revisa la carpeta de spam y confirma que usas tu correo institucional. Si pasados unos "
                            + "minutos no llega, abre un ticket para que un tecnico verifique tu correo registrado.")
    );

    /** FAQs from earlier seeder versions that must no longer exist. */
    private static final List<String> OBSOLETE_QUESTIONS = List.of(
            "no puedo ingresar al aula virtual",
            "no veo mis notas",
            "cuando se publican mis notas",
            "como me matriculo en una materia",
            "como contacto a un tecnico de soporte");

    private FaqSeeder() {
    }

    public static void seedIfEmpty() {
        String adminEmail = UserSeeder.resolveAdminEmail();
        EntityManager em = HibernateUtil.getEntityManager();
        EntityTransaction tx = em.getTransaction();
        int created = 0;
        int removed;

        try {
            tx.begin();

            User admin = em.createQuery(
                    "SELECT u FROM User u WHERE LOWER(u.email) = LOWER(:email)",
                    User.class)
                    .setParameter("email", adminEmail)
                    .setMaxResults(1)
                    .getResultStream()
                    .findFirst()
                    .orElseThrow(() -> new IllegalStateException(
                            "Admin user not found. Run UserSeeder first."));

            removed = em.createQuery("DELETE FROM Faq f WHERE LOWER(f.question) IN :questions")
                    .setParameter("questions", OBSOLETE_QUESTIONS)
                    .executeUpdate();

            for (FaqDefinition def : DEFAULT_FAQS) {
                Long existingCount = em.createQuery(
                        "SELECT COUNT(f) FROM Faq f WHERE LOWER(f.question) = LOWER(:question)",
                        Long.class)
                        .setParameter("question", def.question())
                        .getSingleResult();

                if (existingCount == null || existingCount == 0L) {
                    Faq faq = new Faq();
                    faq.setUser(admin);
                    faq.setQuestion(def.question());
                    faq.setAnswer(def.answer());
                    em.persist(faq);
                    created++;
                }
            }
            tx.commit();
            AppLogger.info(LOG_SOURCE, "FAQs verified. New FAQs inserted: " + created + ", obsolete removed: " + removed);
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
