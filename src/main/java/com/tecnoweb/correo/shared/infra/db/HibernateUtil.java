package com.tecnoweb.correo.shared.infra.db;

import io.github.cdimascio.dotenv.Dotenv;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.Persistence;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Consumer;

public class HibernateUtil {

    private static final EntityManagerFactory emf;

    static {
        try {
            Dotenv dotenv = Dotenv.load();
            String host = dotenv.get("DB_HOST", "localhost");
            String port = dotenv.get("DB_PORT", "5432");
            String database = dotenv.get("DB_DATABASE", "postgres");
            String user = dotenv.get("DB_USER", "postgres");
            String pass = dotenv.get("DB_PASS", "");

            Map<String, Object> props = new HashMap<>();
            props.put("jakarta.persistence.jdbc.driver", "org.postgresql.Driver");
            props.put("jakarta.persistence.jdbc.url", "jdbc:postgresql://" + host + ":" + port + "/" + database);
            props.put("jakarta.persistence.jdbc.user", user);
            props.put("jakarta.persistence.jdbc.password", pass);

            emf = Persistence.createEntityManagerFactory("sanamedPU", props);
            System.out.println("[Hibernate] Conexion a la base de datos inicializada correctamente.");
        } catch (Exception e) {
            System.out.println("[Hibernate] Error al inicializar conexion a la base de datos: " + e.getMessage());
            throw e;
        }
    }

    public static EntityManager getEntityManager() {
        return emf.createEntityManager();
    }

    public static void close() {
        if (emf != null && emf.isOpen()) {
            emf.close();
        }
    }

    public static <T> T executeInTransaction(Consumer<EntityManager> action) {
        EntityManager em = getEntityManager();
        try {
            em.getTransaction().begin();
            action.accept(em);
            em.getTransaction().commit();
            return null;
        } catch (Exception e) {
            if (em.getTransaction().isActive()) {
                em.getTransaction().rollback();
            }
            throw new RuntimeException(e);
        } finally {
            em.close();
        }
    }
}
