package com.tecnoweb.correo.core.database;

import com.tecnoweb.correo.core.logging.Logger;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityManagerFactory;
import jakarta.persistence.Persistence;
import java.util.HashMap;
import java.util.Map;
import java.util.logging.Level;

public class ConexionDatabase implements AutoCloseable {
    private static final String UNIDAD_PERSISTENCIA = "sanamedPU";
    private static final String TIEMPO_ESPERA_CONEXION_MS = "5000";

    static {
        silenciarRegistrosDeHibernate();
    }

    private final ConfiguracionBd configuracion;
    private final Logger logger;
    private EntityManagerFactory fabrica;

    public ConexionDatabase(ConfiguracionBd configuracion, Logger logger) {
        this.configuracion = configuracion;
        this.logger = logger;
    }

    public synchronized void conectar() {
        obtenerFabrica();
    }

    public EntityManager crearGestor() {
        try {
            return obtenerFabrica().createEntityManager();
        } catch (ErrorBaseDatos ex) {
            throw ex;
        } catch (RuntimeException ex) {
            throw new ErrorBaseDatos(ex, ErrorBaseDatos.Tipo.CONEXION);
        }
    }

    @Override
    public synchronized void close() {
        if (hayFabricaAbierta()) {
            fabrica.close();
        }
    }

    private synchronized EntityManagerFactory obtenerFabrica() {
        if (hayFabricaAbierta()) {
            return fabrica;
        }
        return conectarConReintento();
    }

    private EntityManagerFactory conectarConReintento() {
        long espera = configuracion.esperaInicialMs();
        RuntimeException ultimoFallo = null;
        for (int intento = 1; intento <= configuracion.maxIntentosConexion(); intento++) {
            try {
                abrirFabrica();
                logger.exito("Conexión con PostgreSQL establecida");
                return fabrica;
            } catch (RuntimeException ex) {
                ultimoFallo = ex;
                logger.advertir("No se pudo conectar con la base de datos (intento " + intento + " de "
                        + configuracion.maxIntentosConexion() + "): " + ex.getMessage());
                esperar(espera);
                espera *= 2;
            }
        }
        throw new ErrorBaseDatos(ultimoFallo, ErrorBaseDatos.Tipo.CONEXION);
    }

    private synchronized void abrirFabrica() {
        fabrica = Persistence.createEntityManagerFactory(UNIDAD_PERSISTENCIA, armarPropiedades());
    }

    private boolean hayFabricaAbierta() {
        return fabrica != null && fabrica.isOpen();
    }

    private Map<String, Object> armarPropiedades() {
        Map<String, Object> propiedades = new HashMap<>();
        propiedades.put("jakarta.persistence.jdbc.driver", "org.postgresql.Driver");
        propiedades.put("jakarta.persistence.jdbc.url", configuracion.url());
        propiedades.put("jakarta.persistence.jdbc.user", configuracion.usuario());
        propiedades.put("jakarta.persistence.jdbc.password", configuracion.contrasenia());
        propiedades.put("hibernate.show_sql", configuracion.mostrarSql());
        propiedades.put("hibernate.format_sql", configuracion.formatearSql());
        propiedades.put("hibernate.connection.provider_class",
                "org.hibernate.hikaricp.internal.HikariCPConnectionProvider");
        propiedades.put("hibernate.hikari.minimumIdle", "1");
        propiedades.put("hibernate.hikari.maximumPoolSize", "5");
        propiedades.put("hibernate.hikari.connectionTimeout", TIEMPO_ESPERA_CONEXION_MS);
        return propiedades;
    }

    private static void esperar(long milisegundos) {
        try {
            Thread.sleep(milisegundos);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new ErrorBaseDatos(ex, ErrorBaseDatos.Tipo.CONEXION);
        }
    }

    private static void silenciarRegistrosDeHibernate() {
        java.util.logging.Logger.getLogger("org.hibernate").setLevel(Level.WARNING);
        java.util.logging.Logger.getLogger("org.hibernate.SQL").setLevel(Level.WARNING);
        java.util.logging.Logger.getLogger("org.hibernate.orm.jdbc.bind").setLevel(Level.WARNING);
        java.util.logging.Logger.getLogger("jakarta.persistence").setLevel(Level.WARNING);
        java.util.logging.Logger.getLogger("org.hibernate.cache").setLevel(Level.SEVERE);
        java.util.logging.Logger.getLogger("org.hibernate.engine.jdbc.connections.internal").setLevel(Level.SEVERE);
        java.util.logging.Logger.getLogger("com.zaxxer.hikari").setLevel(Level.SEVERE);
    }
}
