package com.tecnoweb.correo.core.seeders;

import com.tecnoweb.correo.core.logging.Logger;

public class DatabaseSeeder {
    private final RolSeeder rolSeeder;
    private final UsuarioSeeder usuarioSeeder;
    private final Logger logger;

    public DatabaseSeeder(RolSeeder rolSeeder, UsuarioSeeder usuarioSeeder, Logger logger) {
        this.rolSeeder = rolSeeder;
        this.usuarioSeeder = usuarioSeeder;
        this.logger = logger;
    }

    public void sembrarSiNoExiste() {
        logger.informar("Ejecutando semillas de la base de datos");
        rolSeeder.sembrarSiNoExiste();
        usuarioSeeder.sembrarSiNoExiste();
        logger.exito("Semillas completadas (Rol, Usuario)");
    }
}
