package com.tecnoweb.correo.shared.infra.db.seeders;

import com.tecnoweb.correo.shared.infra.db.HibernateUtil;
import com.tecnoweb.correo.shared.infra.db.models.Category;
import com.tecnoweb.correo.shared.infra.logging.AppLogger;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityTransaction;
import java.util.List;

/**
 * Seeds default university and Moodle support categories in table {@code categoria}
 * if they do not exist yet.
 */
public final class CategorySeeder {

    private static final String LOG_SOURCE = "SEED_CATEGORY";

    private record CategoryDefinition(String name, String description) {
    }

    private static final List<CategoryDefinition> DEFAULT_CATEGORIES = List.of(
            new CategoryDefinition(
                    "Acceso y Cuentas",
                    "Problemas de inicio de sesion, recuperacion de contrasena, cuenta bloqueada o correo institucional"),
            new CategoryDefinition(
                    "Moodle - Cursos y Matriculacion",
                    "Materias faltantes, errores de matriculacion, acceso a aulas virtuales y sincronizacion de grupos"),
            new CategoryDefinition(
                    "Moodle - Actividades y Evaluaciones",
                    "Incidencias con entrega de tareas, cuestionarios, examenes en linea, foros y calificaciones"),
            new CategoryDefinition(
                    "Moodle - Recursos y Contenidos",
                    "Problemas para subir, descargar o visualizar archivos, videos, enlaces y material docente"),
            new CategoryDefinition(
                    "Sistema Academico e Inscripciones",
                    "Consultas y fallos relacionados con inscripcion de materias, horarios, historial academico y notas"),
            new CategoryDefinition(
                    "Infraestructura y Conectividad",
                    "Fallas de red Wi-Fi del campus, laboratorios, equipos de aula o servicios universitarios en linea"),
            new CategoryDefinition(
                    "Certificados y Tramites Digitales",
                    "Soporte para solicitudes de constancias, certificados digitales, carnet universitario y tramites"),
            new CategoryDefinition(
                    "Soporte General",
                    "Otras consultas tecnicas o solicitudes de ayuda universitaria no cubiertas por las demas categorias")
    );

    private CategorySeeder() {
    }

    public static void seedIfEmpty() {
        EntityManager em = HibernateUtil.getEntityManager();
        EntityTransaction tx = em.getTransaction();
        int created = 0;

        try {
            tx.begin();
            for (CategoryDefinition def : DEFAULT_CATEGORIES) {
                Long existingCount = em.createQuery(
                                "SELECT COUNT(c) FROM Category c WHERE LOWER(c.name) = LOWER(:name)",
                                Long.class)
                        .setParameter("name", def.name())
                        .getSingleResult();

                if (existingCount == null || existingCount == 0L) {
                    Category category = new Category();
                    category.setName(def.name());
                    category.setDescription(def.description());
                    category.setActive(Boolean.TRUE);
                    em.persist(category);
                    created++;
                }
            }
            tx.commit();
            AppLogger.info(LOG_SOURCE, "Categories verified. New categories inserted: " + created);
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
