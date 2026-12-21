package com.tecnoweb.correo.core.database;

import com.tecnoweb.correo.core.logging.ConfiguradorLogs;
import com.tecnoweb.correo.core.logging.Logger;
import com.tecnoweb.correo.core.seeders.CategoriaSeeder;
import com.tecnoweb.correo.core.seeders.DatabaseSeeder;
import com.tecnoweb.correo.core.seeders.FaqSeeder;
import com.tecnoweb.correo.core.seeders.PrioridadSeeder;
import com.tecnoweb.correo.core.seeders.RolSeeder;
import com.tecnoweb.correo.core.seeders.UsuarioSeeder;
import com.tecnoweb.correo.core.seguridad.HashContrasenia;
import io.github.cdimascio.dotenv.Dotenv;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;
import java.util.Arrays;
import java.util.function.Function;

public class ConsolaBd {
    private static final String COMANDO_BASE =
            "./mvnw exec:java -Dexec.mainClass=\"com.tecnoweb.correo.core.database.ConsolaBd\" -Dexec.args=\"";

    public static void main(String[] args) {
        Logger logger = ConfiguradorLogs.crearLogger("DATABASE");
        if (args.length == 0) {
            mostrarUso(logger);
            return;
        }

        Function<String, String> entorno = Dotenv.configure().ignoreIfMissing().load()::get;
        ConfiguracionBd configuracion = ConfiguracionBd.desde(entorno);
        switch (args[0]) {
            case "migrar" -> migrar(configuracion, logger);
            case "seed" -> sembrar(configuracion, logger);
            case "reset" -> reiniciar(configuracion, args, logger);
            default -> mostrarUso(logger);
        }
    }

    private static void migrar(ConfiguracionBd configuracion, Logger logger) {
        try {
            int aplicadas = new MigracionesDeEsquema(configuracion).aplicar();
            logger.exito("migrar: " + aplicadas + " migraciones aplicadas");
        } catch (RuntimeException ex) {
            registrarErrorBd(logger, "ejecutar las migraciones", configuracion, ex);
            System.exit(1);
        }
    }

    private static void sembrar(ConfiguracionBd configuracion, Logger logger) {
        try (ConexionBd conexion = new ConexionBd(configuracion)) {
            Db.iniciar(conexion);
            RolSeeder rolSeeder = new RolSeeder(logger);
            UsuarioSeeder usuarioSeeder = new UsuarioSeeder(new HashContrasenia(), logger);
            new DatabaseSeeder(rolSeeder, usuarioSeeder, new CategoriaSeeder(logger), new PrioridadSeeder(logger),
                    new FaqSeeder(logger), logger).sembrarSiNoExiste();
        } catch (RuntimeException ex) {
            registrarErrorBd(logger, "ejecutar los seeders", configuracion, ex);
            System.exit(1);
        }
    }

    private static void reiniciar(ConfiguracionBd configuracion, String[] args, Logger logger) {
        if (!Arrays.asList(args).contains("--confirm")) {
            logger.error("Para resetear la base usa: reset --confirm");
            return;
        }
        try (Connection conexion = DriverManager.getConnection(
                configuracion.url(), configuracion.usuario(), configuracion.contrasenia());
                Statement sentencia = conexion.createStatement()) {
            sentencia.execute("DROP SCHEMA public CASCADE");
            sentencia.execute("CREATE SCHEMA public");
            sentencia.execute("GRANT ALL ON SCHEMA public TO public");
            sentencia.execute("GRANT ALL ON SCHEMA public TO " + entrecomillar(configuracion.usuario()));
            logger.exito("Base de datos reseteada");
        } catch (Exception ex) {
            registrarErrorBd(logger, "resetear la base de datos", configuracion, ex);
            System.exit(1);
        }
    }

    private static void registrarErrorBd(Logger logger, String accion, ConfiguracionBd configuracion, Throwable error) {
        if (ErrorBaseDatos.esErrorDeConexionODestino(error)) {
            logger.error(ErrorBaseDatos.describirFalloDeConexion(error, configuracion), error);
            return;
        }
        logger.error("No se pudo " + accion + " en " + ErrorBaseDatos.ubicacionDe(error)
                + " | Causa: " + ErrorBaseDatos.describirCausaRaiz(error), error);
    }

    private static String entrecomillar(String identificador) {
        return '"' + identificador.replace("\"", "\"\"") + '"';
    }

    private static void mostrarUso(Logger logger) {
        logger.informar("Migrar: " + COMANDO_BASE + "migrar\"");
        logger.informar("Seed: " + COMANDO_BASE + "seed\"");
        logger.informar("Reset: " + COMANDO_BASE + "reset --confirm\"");
    }
}
