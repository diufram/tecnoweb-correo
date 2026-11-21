package com.tecnoweb.correo.core.database.seeders;

import com.tecnoweb.correo.core.logging.Bitacora;

/**
 * Coordina las semillas de la base de datos: roles, usuarios, categorias y FAQ.
 */
public final class DatabaseSeeder {

    private static volatile boolean sembrado = false;

    private DatabaseSeeder() {
    }

    public static void sembrarSiNoExiste() {
        if (sembrado) {
            return;
        }
        synchronized (DatabaseSeeder.class) {
            if (sembrado) {
                return;
            }
            Bitacora.cajaInicio("Ejecutando semillas de la base de datos");
            try {
                RolSeeder.sembrarSiNoExiste();
                UsuarioSeeder.sembrarSiNoExiste();
                CategoriaSeeder.sembrarSiNoExiste();
                FaqSeeder.sembrarSiNoExiste();
                sembrado = true;
                Bitacora.cajaFin("SUCCESS", "Semillas completadas (Rol, Usuario, Categoria, Faq)");
            } catch (RuntimeException ex) {
                Bitacora.error("DATABASE", "Error en las semillas: " + ex.getMessage());
                throw ex;
            }
        }
    }
}
