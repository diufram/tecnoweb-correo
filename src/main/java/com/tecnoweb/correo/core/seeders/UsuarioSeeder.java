package com.tecnoweb.correo.core.seeders;

import com.tecnoweb.correo.core.logging.Logger;
import com.tecnoweb.correo.core.models.Rol;
import com.tecnoweb.correo.core.models.Usuario;
import com.tecnoweb.correo.core.repositorios.RolRepositorio;
import com.tecnoweb.correo.core.repositorios.UsuarioRepositorio;
import com.tecnoweb.correo.core.seguridad.HashContrasenia;
import com.tecnoweb.correo.core.seguridad.RolSistema;

public class UsuarioSeeder {
    private static final String CORREO_DIRECTOR = "erickaricari@gmail.com";
    private static final String CORREO_ESTUDIANTE = "madtiasramos@gmail.com";
    private static final String CORREO_DOCENTE = "rupertodelgado05@gmail.com";
    private static final String CONTRASENIA_INICIAL = "password";

    private final UsuarioRepositorio usuarios;
    private final RolRepositorio roles;
    private final HashContrasenia hash;
    private final Logger logger;

    public UsuarioSeeder(UsuarioRepositorio usuarios, RolRepositorio roles, HashContrasenia hash, Logger logger) {
        this.usuarios = usuarios;
        this.roles = roles;
        this.hash = hash;
        this.logger = logger;
    }

    public void sembrarSiNoExiste() {
        sembrar(CORREO_DIRECTOR, RolSistema.DIRECTOR, "Admin", "Director");
        sembrar(CORREO_ESTUDIANTE, RolSistema.ESTUDIANTE, "Matias", "Franco");
        sembrar(CORREO_DOCENTE, RolSistema.DOCENTE, "Ruperto", "Delgado");
    }

    private void sembrar(String correo, RolSistema rolSistema, String nombre, String apellido) {
        if (usuarios.existePorCorreo(correo)) {
            logger.informar("El usuario " + rolSistema + " ya existe: " + correo);
            return;
        }
        Rol rol = roles.buscarPorNombre(rolSistema.name()).orElseThrow(() -> new IllegalStateException(
                "No se encontró el rol " + rolSistema + ". Ejecuta RolSeeder primero."));
        Usuario usuario = new Usuario();
        usuario.setRol(rol);
        usuario.setNombre(nombre);
        usuario.setApellido(apellido);
        usuario.setCorreo(correo);
        usuario.setContrasenia(hash.hashear(CONTRASENIA_INICIAL));
        usuario.setActivo(true);
        usuarios.crear(usuario);
        logger.exito("Usuario " + rolSistema + " sembrado: " + correo);
    }
}
