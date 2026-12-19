package com.tecnoweb.correo.core.database;

import com.tecnoweb.correo.core.logging.ConfiguradorLogs;
import com.tecnoweb.correo.core.logging.Logger;
import com.tecnoweb.correo.core.repositorios.RolRepositorio;
import com.tecnoweb.correo.core.repositorios.UsuarioRepositorio;
import com.tecnoweb.correo.core.seeders.DatabaseSeeder;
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
            case "seed" -> sembrar(configuracion, entorno, logger);
            case "reset" -> reiniciar(configuracion, args, logger);
            default -> mostrarUso(logger);
        }
    }

    private static void migrar(ConfiguracionBd configuracion, Logger logger) {
        try (ConexionDatabase conexion = new ConexionDatabase(configuracion, logger)) {
            conexion.conectar();
            logger.exito("migrar: el esquema está creado y actualizado según los modelos");
        }
    }

    private static void sembrar(ConfiguracionBd configuracion, Function<String, String> entorno, Logger logger) {
        try (ConexionDatabase conexion = new ConexionDatabase(configuracion, logger)) {
            conexion.conectar();
            Transacciones transacciones = new Transacciones(conexion);
            RolRepositorio roles = new RolRepositorio(transacciones);
            UsuarioRepositorio usuarios = new UsuarioRepositorio(transacciones);
            RolSeeder rolSeeder = new RolSeeder(roles, logger);
            UsuarioSeeder usuarioSeeder = new UsuarioSeeder(usuarios, roles, new HashContrasenia(), entorno, logger);
            new DatabaseSeeder(rolSeeder, usuarioSeeder, logger).sembrarSiNoExiste();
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
            logger.error("No se pudo resetear la base de datos", ex);
        }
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
