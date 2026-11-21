package com.tecnoweb.correo.core.database;

import com.tecnoweb.correo.core.database.seeders.DatabaseSeeder;
import com.tecnoweb.correo.core.logging.Bitacora;
import com.tecnoweb.correo.core.logging.ConfiguradorLogs;

public class ConsolaBd {

    public static void main(String[] args) {
        ConfiguradorLogs.configurar();
        Bitacora.configurar(true);

        if (args.length == 0) {
            mostrarUso();
            return;
        }

        String command = args[0];
        if ("migrar".equals(command)) {
            migrar();
            return;
        }

        if ("seed".equals(command)) {
            try {
                ConexionBd.getGestorEntidades().close();
                Bitacora.exito("DATABASE", "Conexion verificada");
                DatabaseSeeder.sembrarSiNoExiste();
            } finally {
                ConexionBd.close();
            }
            return;
        }

        if ("reset".equals(command)) {
            if (!tieneArgumento(args, "--confirm")) {
                Bitacora.error("DATABASE", "Para resetear la base usa: reset --confirm");
                return;
            }
            ReiniciadorBd.reiniciarEsquemaPublico();
            Bitacora.exito("DATABASE", "Base de datos reseteada");
            return;
        }

        mostrarUso();
    }

    /** Crea o actualiza las tablas a partir de los modelos (Hibernate aplica el esquema al abrir la conexión). */
    private static void migrar() {
        try {
            ConexionBd.getGestorEntidades().close();
            Bitacora.exito("DATABASE", "migrar: el esquema de la base de datos está creado y actualizado según los modelos");
        } finally {
            ConexionBd.close();
        }
    }

    private static boolean tieneArgumento(String[] args, String expected) {
        for (String arg : args) {
            if (expected.equals(arg)) {
                return true;
            }
        }
        return false;
    }

    private static void mostrarUso() {
        Bitacora.cajaInicio("DATABASE CLI");
        Bitacora.cajaLinea("Migrar", "./mvnw exec:java -Dexec.mainClass=\"com.tecnoweb.correo.core.database.ConsolaBd\" -Dexec.args=\"migrar\"");
        Bitacora.cajaLinea("Seed", "./mvnw exec:java -Dexec.mainClass=\"com.tecnoweb.correo.core.database.ConsolaBd\" -Dexec.args=\"seed\"");
        Bitacora.cajaLinea("Reset", "./mvnw exec:java -Dexec.mainClass=\"com.tecnoweb.correo.core.database.ConsolaBd\" -Dexec.args=\"reset --confirm\"");
        Bitacora.cajaFin("INFO", "Comandos disponibles");
    }
}
