package com.tecnoweb.correo.pruebas;

import static org.junit.jupiter.api.Assumptions.assumeTrue;

import com.tecnoweb.correo.core.database.ConexionBd;
import com.tecnoweb.correo.core.database.ConfiguracionBd;
import com.tecnoweb.correo.core.database.Db;
import com.tecnoweb.correo.core.database.MigracionesDeEsquema;
import io.github.cdimascio.dotenv.Dotenv;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;

public final class BaseDeDatosDePrueba implements AutoCloseable {
    private static final String TABLA_DE_HISTORIAL_DE_FLYWAY = "flyway_schema_history";

    private final ConfiguracionBd administrador;
    private final ConfiguracionBd propia;
    private final ConexionBd conexion;

    private BaseDeDatosDePrueba(ConfiguracionBd administrador, ConfiguracionBd propia) {
        this.administrador = administrador;
        this.propia = propia;
        new MigracionesDeEsquema(propia).aplicar();
        this.conexion = new ConexionBd(propia);
        Db.iniciar(conexion);
    }

    public static BaseDeDatosDePrueba abrir() {
        ConfiguracionBd administrador = ConfiguracionBd.desde(Dotenv.configure().ignoreIfMissing().load()::get);
        String nombre = "tecnoweb_prueba_" + UUID.randomUUID().toString().replace("-", "").substring(0, 12);
        try {
            ejecutarComoAdministrador(administrador, "CREATE DATABASE " + nombre);
        } catch (SQLException ex) {
            assumeTrue(false, "No hay un PostgreSQL disponible para las pruebas: " + ex.getMessage());
        }
        ConfiguracionBd propia = new ConfiguracionBd(administrador.host(), administrador.puerto(), nombre,
                administrador.usuario(), administrador.contrasenia());
        return new BaseDeDatosDePrueba(administrador, propia);
    }

    public void limpiar() {
        List<String> tablas = Db.consultar("SELECT tablename FROM pg_tables WHERE schemaname = 'public' "
                + "AND tablename <> '" + TABLA_DE_HISTORIAL_DE_FLYWAY + "'", fila -> fila.getString(1));
        Db.ejecutar("TRUNCATE " + tablas.stream().collect(Collectors.joining(", ")) + " RESTART IDENTITY CASCADE");
    }

    @Override
    public void close() {
        conexion.close();
        try {
            ejecutarComoAdministrador(administrador, "DROP DATABASE " + propia.baseDatos() + " WITH (FORCE)");
        } catch (SQLException ex) {
            throw new IllegalStateException("No se pudo borrar la base de pruebas " + propia.baseDatos(), ex);
        }
    }

    private static void ejecutarComoAdministrador(ConfiguracionBd configuracion, String sql) throws SQLException {
        try (Connection enlace = DriverManager.getConnection(configuracion.url(), configuracion.usuario(),
                configuracion.contrasenia()); Statement sentencia = enlace.createStatement()) {
            sentencia.execute(sql);
        }
    }
}
