package com.tecnoweb.correo.core.database;

import com.tecnoweb.correo.core.logging.ConfiguradorLogs;
import com.tecnoweb.correo.core.logging.Logger;
import com.tecnoweb.correo.core.seeders.CategoriaSeeder;
import com.tecnoweb.correo.core.seeders.DatabaseSeeder;
import com.tecnoweb.correo.core.seeders.FaqSeeder;
import com.tecnoweb.correo.core.seeders.PrioridadSeeder;
import com.tecnoweb.correo.core.seeders.RolSeeder;
import com.tecnoweb.correo.core.seeders.TicketVolumenSeeder;
import com.tecnoweb.correo.core.seeders.UsuarioSeeder;
import com.tecnoweb.correo.core.seguridad.HashContrasenia;
import io.github.cdimascio.dotenv.Dotenv;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.Statement;
import java.util.Arrays;
import java.util.List;
import java.util.function.Function;

public class ConsolaBd {
    private static final String COMANDO_BASE =
            "./mvnw compile exec:java -Dexec.mainClass=\"com.tecnoweb.correo.core.database.ConsolaBd\" -Dexec.args=\"";

    public static void main(String[] args) {
        Logger logger = ConfiguradorLogs.crearLogger("DATABASE");
        if (args.length == 0) {
            mostrarUso(logger);
            return;
        }

        List<String> argumentos = Arrays.asList(args);
        boolean incluirVolumen = argumentos.contains("--volumen");
        Function<String, String> entorno = Dotenv.configure().ignoreIfMissing().load()::get;
        ConfiguracionBd configuracionOriginal = ConfiguracionBd.desde(entorno);
        try (TunelSshBd tunel = TunelSshBd.abrir(configuracionOriginal, ConfiguracionSshBd.desde(entorno), logger)) {
            ConfiguracionBd configuracion = tunel.configuracionEfectiva();
            switch (args[0]) {
                case "migrar" -> migrar(configuracion, logger);
                case "seed" -> sembrar(configuracion, incluirVolumen, logger);
                case "seed-volumen" -> sembrar(configuracion, true, logger);
                case "reset" -> reiniciar(configuracion, argumentos, logger);
                case "reconstruir" -> reconstruir(configuracion, argumentos, incluirVolumen, logger);
                default -> mostrarUso(logger);
            }
        } catch (IllegalArgumentException | IllegalStateException ex) {
            logger.error(ex.getMessage(), ex);
            System.exit(1);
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

    private static void sembrar(ConfiguracionBd configuracion, boolean incluirVolumen, Logger logger) {
        try (ConexionBd conexion = new ConexionBd(configuracion)) {
            Db.iniciar(conexion);
            HashContrasenia hash = new HashContrasenia();
            RolSeeder rolSeeder = new RolSeeder(logger);
            UsuarioSeeder usuarioSeeder = new UsuarioSeeder(hash, logger);
            new DatabaseSeeder(rolSeeder, usuarioSeeder, new CategoriaSeeder(logger), new PrioridadSeeder(logger),
                    new FaqSeeder(logger), logger).sembrarSiNoExiste();
            if (incluirVolumen) {
                new TicketVolumenSeeder(hash, logger).sembrarSiNoExiste();
            }
        } catch (RuntimeException ex) {
            registrarErrorBd(logger, "ejecutar los seeders", configuracion, ex);
            System.exit(1);
        }
    }

    private static boolean reiniciar(ConfiguracionBd configuracion, List<String> argumentos, Logger logger) {
        if (!argumentos.contains("--confirm")) {
            logger.error("Para eliminar las tablas usa --confirm (ej.: reset --confirm o reconstruir --confirm)");
            return false;
        }
        try {
            ejecutarReinicioDeEsquema(configuracion);
            logger.exito("Base de datos reseteada (esquema public recreado)");
            return true;
        } catch (Exception ex) {
            if (MigracionesDeEsquema.esBaseInexistente(ex) && MigracionesDeEsquema.crearBaseSiNoExiste(configuracion)) {
                logger.exito("Base de datos '" + configuracion.baseDatos() + "' creada automáticamente");
                return true;
            }
            registrarErrorBd(logger, "resetear la base de datos", configuracion, ex);
            System.exit(1);
            return false;
        }
    }

    private static void ejecutarReinicioDeEsquema(ConfiguracionBd configuracion) throws Exception {
        try (Connection conexion = DriverManager.getConnection(
                configuracion.url(), configuracion.usuario(), configuracion.contrasenia());
                Statement sentencia = conexion.createStatement()) {
            sentencia.execute("DROP SCHEMA public CASCADE");
            sentencia.execute("CREATE SCHEMA public");
            sentencia.execute("GRANT ALL ON SCHEMA public TO public");
            sentencia.execute("GRANT ALL ON SCHEMA public TO " + entrecomillar(configuracion.usuario()));
        }
    }

    private static void reconstruir(ConfiguracionBd configuracion, List<String> argumentos, boolean incluirVolumen,
            Logger logger) {
        if (!reiniciar(configuracion, argumentos, logger)) {
            return;
        }
        migrar(configuracion, logger);
        sembrar(configuracion, incluirVolumen, logger);
        logger.exito("Base de datos reconstruida y sembrada correctamente"
                + (incluirVolumen ? " (incluyendo volumen de tickets)" : ""));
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
        logger.informar("Seed base: " + COMANDO_BASE + "seed\"");
        logger.informar("Seed con volumen (50 tickets): " + COMANDO_BASE + "seed-volumen\"");
        logger.informar("Resetear tablas: " + COMANDO_BASE + "reset --confirm\"");
        logger.informar("Reconstruir todo (reset + migrar + seed): " + COMANDO_BASE + "reconstruir --confirm\"");
        logger.informar("Reconstruir todo + volumen: " + COMANDO_BASE + "reconstruir --confirm --volumen\"");
    }
}
