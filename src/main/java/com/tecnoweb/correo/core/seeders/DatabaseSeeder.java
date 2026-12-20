package com.tecnoweb.correo.core.seeders;

import com.tecnoweb.correo.core.logging.Logger;

public class DatabaseSeeder {
    private final RolSeeder rolSeeder;
    private final UsuarioSeeder usuarioSeeder;
    private final CategoriaSeeder categoriaSeeder;
    private final PrioridadSeeder prioridadSeeder;
    private final FaqSeeder faqSeeder;
    private final Logger logger;

    public DatabaseSeeder(RolSeeder rolSeeder, UsuarioSeeder usuarioSeeder, CategoriaSeeder categoriaSeeder,
            PrioridadSeeder prioridadSeeder, FaqSeeder faqSeeder, Logger logger) {
        this.rolSeeder = rolSeeder;
        this.usuarioSeeder = usuarioSeeder;
        this.categoriaSeeder = categoriaSeeder;
        this.prioridadSeeder = prioridadSeeder;
        this.faqSeeder = faqSeeder;
        this.logger = logger;
    }

    public void sembrarSiNoExiste() {
        logger.informar("Ejecutando semillas de la base de datos");
        rolSeeder.sembrarSiNoExiste();
        usuarioSeeder.sembrarSiNoExiste();
        categoriaSeeder.sembrarSiNoExiste();
        prioridadSeeder.sembrarSiNoExiste();
        faqSeeder.sembrarSiNoExiste();
        logger.exito("Semillas completadas (Rol, Usuario, Categoria, Prioridad, Faq)");
    }
}
