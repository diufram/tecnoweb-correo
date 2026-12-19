package com.tecnoweb.correo.core.seeders;

import com.tecnoweb.correo.core.logging.Logger;
import com.tecnoweb.correo.core.models.Rol;
import com.tecnoweb.correo.core.repositorios.RolRepositorio;
import com.tecnoweb.correo.core.seguridad.RolSistema;
import java.util.Arrays;

public class RolSeeder {
    private final RolRepositorio roles;
    private final Logger logger;

    public RolSeeder(RolRepositorio roles, Logger logger) {
        this.roles = roles;
        this.logger = logger;
    }

    public void sembrarSiNoExiste() {
        long creados = Arrays.stream(RolSistema.values()).filter(this::sembrar).count();
        logger.informar("Roles verificados. Roles nuevos insertados: " + creados);
    }

    private boolean sembrar(RolSistema rolSistema) {
        if (roles.buscarPorCodigo(rolSistema.getCodigo()).isPresent()) {
            return false;
        }
        Rol rol = new Rol();
        rol.setCodigo(rolSistema.getCodigo());
        rol.setNombre(rolSistema.name());
        rol.setDescripcion(rolSistema.getDescripcion());
        rol.setEsInterno(rolSistema.esInterno());
        roles.crear(rol);
        return true;
    }
}
