package com.tecnoweb.correo.shared.infra.db;

import io.github.cdimascio.dotenv.Dotenv;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.Persistence;
import java.util.HashMap;
import java.util.Map;
import java.util.function.Consumer;
import java.util.logging.Level;
import java.util.logging.Logger;

public class HibernateUtil {

    static {
        Logger.getLogger("org.hibernate").setLevel(Level.WARNING);
        Logger.getLogger("org.hibernate.SQL").setLevel(Level.WARNING);
        Logger.getLogger("org.hibernate.orm.jdbc.bind").setLevel(Level.WARNING);
        Logger.getLogger("jakarta.persistence").setLevel(Level.WARNING);
        Logger.getLogger("org.hibernate.validator").setLevel(Level.WARNING);
        Logger.getLogger("org.hibernate.cache").setLevel(Level.SEVERE);
        Logger.getLogger("org.hibernate.engine.jdbc.connections.internal").setLevel(Level.SEVERE);
        Logger.getLogger("org.hibernate.engine.jdbc.connections.internal.DriverManagerConnectionProviderImpl").setLevel(Level.SEVERE);
        Logger.getLogger("com.zaxxer.hikari").setLevel(Level.SEVERE);
    }

    private static final Logger LOGGER = Logger.getLogger(HibernateUtil.class.getName());
    private static final EntityManagerFactory emf;

    static {
        try {
            Dotenv dotenv = Dotenv.load();
            String host = dotenv.get("DB_HOST", "localhost");
            String port = dotenv.get("DB_PORT", "5432");
            String database = dotenv.get("DB_DATABASE", "postgres");
            String user = dotenv.get("DB_USER", "postgres");
            String pass = dotenv.get("DB_PASS", "");
            boolean showSql = parseBoolean(dotenv.get("HIBERNATE_SHOW_SQL", "false"));
            boolean formatSql = parseBoolean(dotenv.get("HIBERNATE_FORMAT_SQL", "false"));

            Map<String, Object> props = new HashMap<>();
            props.put("jakarta.persistence.jdbc.driver", "org.postgresql.Driver");
            props.put("jakarta.persistence.jdbc.url", "jdbc:postgresql://" + host + ":" + port + "/" + database);
            props.put("jakarta.persistence.jdbc.user", user);
            props.put("jakarta.persistence.jdbc.password", pass);
            props.put("hibernate.show_sql", showSql);
            props.put("hibernate.format_sql", formatSql);
            props.put("hibernate.connection.provider_class", "org.hibernate.hikaricp.internal.HikariCPConnectionProvider");
            props.put("hibernate.hikari.minimumIdle", "1");
            props.put("hibernate.hikari.maximumPoolSize", "5");

            emf = Persistence.createEntityManagerFactory("sanamedPU", props);
        } catch (Exception e) {
            LOGGER.log(Level.SEVERE, "Error al inicializar conexion a la base de datos", e);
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

    private static boolean parseBoolean(String value) {
        return value != null && ("true".equalsIgnoreCase(value) || "1".equals(value) || "yes".equalsIgnoreCase(value));
    }
}
