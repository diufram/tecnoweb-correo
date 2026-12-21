package com.tecnoweb.correo.core.database;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import org.flywaydb.core.Flyway;
import org.flywaydb.core.api.output.MigrateResult;

public class MigracionesDeEsquema {
    private static final String UBICACION_DE_SCRIPTS = "classpath:db/migration";
    private static final String VERSION_DEL_ESQUEMA_INICIAL = "18";
    private static final String ESTADO_BD_INEXISTENTE = "3D000";
    private static final String BD_MANTENIMIENTO = "postgres";

    private final ConfiguracionBd configuracion;

    public MigracionesDeEsquema(ConfiguracionBd configuracion) {
        this.configuracion = configuracion;
    }

    public ConfiguracionBd configuracion() {
        return configuracion;
    }

    public int aplicar() {
        try {
            MigrateResult resultado = configurar().migrate();
            return resultado.migrationsExecuted;
        } catch (RuntimeException ex) {
            if (esBaseInexistente(ex) && crearBaseSiNoExiste(configuracion)) {
                MigrateResult resultado = configurar().migrate();
                return resultado.migrationsExecuted;
            }
            throw ex;
        }
    }

    static boolean esBaseInexistente(Throwable error) {
        for (Throwable actual = error; actual != null; actual = actual.getCause()) {
            if (actual instanceof SQLException sql && ESTADO_BD_INEXISTENTE.equals(sql.getSQLState())) {
                return true;
            }
        }
        return false;
    }

    static boolean crearBaseSiNoExiste(ConfiguracionBd configuracion) {
        if (BD_MANTENIMIENTO.equalsIgnoreCase(configuracion.baseDatos())) {
            return false;
        }
        ConfiguracionBd admin = new ConfiguracionBd(configuracion.host(), configuracion.puerto(), BD_MANTENIMIENTO,
                configuracion.usuario(), configuracion.contrasenia());
        try (Connection conexion = DriverManager.getConnection(admin.url(), admin.usuario(), admin.contrasenia())) {
            try (PreparedStatement consulta = conexion.prepareStatement(
                    "SELECT 1 FROM pg_database WHERE datname = ?")) {
                consulta.setString(1, configuracion.baseDatos());
                try (ResultSet rs = consulta.executeQuery()) {
                    if (rs.next()) {
                        return true;
                    }
                }
            }
            try (Statement sentencia = conexion.createStatement()) {
                String identificador = '"' + configuracion.baseDatos().replace("\"", "\"\"") + '"';
                sentencia.execute("CREATE DATABASE " + identificador);
                return true;
            }
        } catch (SQLException ex) {
            return false;
        }
    }

    private Flyway configurar() {
        return Flyway.configure()
                .dataSource(configuracion.url(), configuracion.usuario(), configuracion.contrasenia())
                .locations(UBICACION_DE_SCRIPTS)
                .baselineOnMigrate(true)
                .baselineVersion(VERSION_DEL_ESQUEMA_INICIAL)
                .load();
    }
}
