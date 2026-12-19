package com.tecnoweb.correo;

import com.tecnoweb.correo.core.database.ConexionDatabase;
import com.tecnoweb.correo.core.database.ConfiguracionBd;
import com.tecnoweb.correo.core.logging.ConfiguradorLogs;
import com.tecnoweb.correo.core.logging.Logger;

public class Main {
    private static ConexionDatabase conexion;
    private static Logger logger;

    public static void main(String[] args) {
        logger = ConfiguradorLogs.crearLogger("SYSTEM");
        Thread.setDefaultUncaughtExceptionHandler(
                (hilo, error) -> logger.error("Excepción no controlada en " + hilo.getName(), error));
        logger.informar("Iniciando el sistema de mesa de ayuda por correo");

        conexion = new ConexionDatabase(ConfiguracionBd.desdeEntorno(), logger.paraOrigen("DATABASE"));
        conexion.conectar();
        Runtime.getRuntime().addShutdownHook(new Thread(Main::apagar, "shutdown-hook"));

        logger.exito("Sistema activo");
    }

    public static void apagar() {
        logger.informar("Apagando el sistema");
        if (conexion != null) {
            conexion.close();
        }
        logger.informar("Apagado completado");
    }
}
