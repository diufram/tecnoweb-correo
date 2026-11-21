package com.tecnoweb.correo.core.db;

import com.tecnoweb.correo.core.db.semillas.SembradorDatos;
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
        if ("seed".equals(command)) {
            try {
                ConexionBd.getGestorEntidades().close();
                Bitacora.exito("DATABASE", "Conexion verificada");
                SembradorDatos.sembrarSiNoExiste();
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
        Bitacora.cajaLinea("Seed", "./mvnw exec:java -Dexec.mainClass=\"com.tecnoweb.correo.core.db.ConsolaBd\" -Dexec.args=\"seed\"");
        Bitacora.cajaLinea("Reset", "./mvnw exec:java -Dexec.mainClass=\"com.tecnoweb.correo.core.db.ConsolaBd\" -Dexec.args=\"reset --confirm\"");
        Bitacora.cajaFin("INFO", "Comandos disponibles");
    }
}
