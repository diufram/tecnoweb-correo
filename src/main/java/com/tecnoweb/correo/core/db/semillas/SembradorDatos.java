package com.tecnoweb.correo.core.db.semillas;

import com.tecnoweb.correo.core.logging.Bitacora;

/**
 * Coordina las semillas de la base de datos: roles, usuarios, categorias y FAQ.
 */
public final class SembradorDatos {

    private static volatile boolean sembrado = false;

    private SembradorDatos() {
    }

    public static void sembrarSiNoExiste() {
        if (sembrado) {
            return;
        }
        synchronized (SembradorDatos.class) {
            if (sembrado) {
                return;
            }
            Bitacora.cajaInicio("Ejecutando semillas de la base de datos");
            try {
                SemillaRol.sembrarSiNoExiste();
                SemillaUsuario.sembrarSiNoExiste();
                SemillaCategoria.sembrarSiNoExiste();
                SemillaFaq.sembrarSiNoExiste();
                sembrado = true;
                Bitacora.cajaFin("SUCCESS", "Semillas completadas (Rol, Usuario, Categoria, Faq)");
            } catch (RuntimeException ex) {
                Bitacora.error("DATABASE", "Error en las semillas: " + ex.getMessage());
                throw ex;
            }
        }
    }
}
