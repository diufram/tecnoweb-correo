package com.tecnoweb.correo.core.seeders;

import com.tecnoweb.correo.core.logging.Logger;
import com.tecnoweb.correo.core.models.Rol;
import com.tecnoweb.correo.core.models.Usuario;
import com.tecnoweb.correo.core.repositorios.RolRepositorio;
import com.tecnoweb.correo.core.repositorios.UsuarioRepositorio;
import com.tecnoweb.correo.core.seguridad.HashContrasenia;
import com.tecnoweb.correo.core.seguridad.RolSistema;
import java.util.function.Function;

public class UsuarioSeeder {
    private static final String CORREO_DIRECTOR_POR_DEFECTO = "erickaricari@gmail.com";
    private static final String CORREO_ESTUDIANTE = "diufram007@gmail.com";
    private static final String CORREO_DOCENTE = "rupertodelgado05@gmail.com";
    private static final String CONTRASENIA_POR_DEFECTO = "cambiar-esta-contrasenia";

    private final UsuarioRepositorio usuarios;
    private final RolRepositorio roles;
    private final HashContrasenia hash;
    private final Function<String, String> entorno;
    private final Logger logger;

    public UsuarioSeeder(UsuarioRepositorio usuarios, RolRepositorio roles, HashContrasenia hash,
            Function<String, String> entorno, Logger logger) {
        this.usuarios = usuarios;
        this.roles = roles;
        this.hash = hash;
        this.entorno = entorno;
        this.logger = logger;
    }

    public void sembrarSiNoExiste() {
        String contrasenia = valorDelEntorno("SEED_CONTRASENIA", CONTRASENIA_POR_DEFECTO);
        sembrar(valorDelEntorno("SEED_ADMIN_EMAIL", CORREO_DIRECTOR_POR_DEFECTO), RolSistema.DIRECTOR, "Admin",
                "Director", contrasenia);
        sembrar(CORREO_ESTUDIANTE, RolSistema.ESTUDIANTE, "Matias", "Franco", contrasenia);
        sembrar(CORREO_DOCENTE, RolSistema.DOCENTE, "Ruperto", "Delgado", contrasenia);
    }

    private void sembrar(String correo, RolSistema rolSistema, String nombre, String apellido, String contrasenia) {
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
        usuario.setContrasenia(hash.hashear(contrasenia));
        usuario.setActivo(true);
        usuarios.crear(usuario);
        logger.exito("Usuario " + rolSistema + " sembrado: " + correo);
    }

    private String valorDelEntorno(String clave, String porDefecto) {
        String valor = entorno.apply(clave);
        return valor == null || valor.isBlank() ? porDefecto : valor.trim();
    }
}
