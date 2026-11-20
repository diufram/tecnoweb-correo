package com.tecnoweb.correo.shared.infra.db;

import com.tecnoweb.correo.shared.infra.db.seeders.DataSeeder;
import com.tecnoweb.correo.shared.infra.logging.AppLogger;
import com.tecnoweb.correo.shared.infra.logging.LoggingConfigurator;

public class DatabaseCli {

    public static void main(String[] args) {
        LoggingConfigurator.configure();
        AppLogger.configure(true);

        if (args.length == 0) {
            printUsage();
            return;
        }

        String command = args[0];
        if ("seed".equals(command)) {
            try {
                HibernateUtil.getEntityManager().close();
                AppLogger.success("DATABASE", "Conexion verificada");
                DataSeeder.seedIfEmpty();
            } finally {
                HibernateUtil.close();
            }
            return;
        }

        if ("reset".equals(command)) {
            if (!hasArg(args, "--confirm")) {
                AppLogger.error("DATABASE", "Para resetear la base usa: reset --confirm");
                return;
            }
            DatabaseResetter.resetPublicSchema();
            AppLogger.success("DATABASE", "Base de datos reseteada");
            return;
        }

        printUsage();
    }

    private static boolean hasArg(String[] args, String expected) {
        for (String arg : args) {
            if (expected.equals(arg)) {
                return true;
            }
        }
        return false;
    }

    private static void printUsage() {
        AppLogger.boxStart("DATABASE CLI");
        AppLogger.boxLine("Seed", "./mvnw exec:java -Dexec.mainClass=\"com.tecnoweb.correo.shared.infra.db.DatabaseCli\" -Dexec.args=\"seed\"");
        AppLogger.boxLine("Reset", "./mvnw exec:java -Dexec.mainClass=\"com.tecnoweb.correo.shared.infra.db.DatabaseCli\" -Dexec.args=\"reset --confirm\"");
        AppLogger.boxEnd("INFO", "Comandos disponibles");
    }
}
