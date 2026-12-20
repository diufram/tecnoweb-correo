package com.tecnoweb.correo;

import com.tecnoweb.correo.core.logging.ConfiguradorLogs;
import com.tecnoweb.correo.core.logging.Logger;
import io.github.cdimascio.dotenv.Dotenv;

public class Main {
    private static Sistema sistema;
    private static Logger logger;

    public static void main(String[] args) {
        logger = ConfiguradorLogs.crearLogger("SYSTEM");
        Thread.setDefaultUncaughtExceptionHandler(
                (hilo, error) -> logger.error("Excepción no controlada en " + hilo.getName(), error));
        logger.informar("Iniciando el sistema de mesa de ayuda por correo");

        sistema = Sistema.construir(Dotenv.configure().ignoreIfMissing().load()::get, logger);
        sistema.migraciones().aplicar();
        Runtime.getRuntime().addShutdownHook(new Thread(Main::apagar, "shutdown-hook"));

        logger.exito("Sistema listo. La lectura periódica del correo se activará con la cola.");
    }

    public static void apagar() {
        logger.informar("Apagando el sistema");
        sistema.conexion().close();
        logger.informar("Apagado completado");
    }
}
