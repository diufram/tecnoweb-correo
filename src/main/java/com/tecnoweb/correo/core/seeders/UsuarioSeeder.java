package com.tecnoweb.correo.core.seeders;

import com.tecnoweb.correo.core.logging.Logger;
import com.tecnoweb.correo.core.models.Categoria;
import com.tecnoweb.correo.core.models.Prioridad;
import com.tecnoweb.correo.core.models.Rol;
import com.tecnoweb.correo.core.models.Usuario;
import com.tecnoweb.correo.core.models.UsuarioCategoria;
import com.tecnoweb.correo.core.models.UsuarioPrioridad;
import com.tecnoweb.correo.core.seguridad.HashContrasenia;
import com.tecnoweb.correo.core.seguridad.RolSistema;
import java.util.List;
import java.util.Optional;

public class UsuarioSeeder {
    private static final String CI_DIRECTOR = "0000001";
    private static final String CI_ESTUDIANTE = "0000002";
    private static final String CI_DOCENTE = "0000003";
    private static final String CORREO_DIRECTOR = "erickaricari@gmail.com";
    private static final String CORREO_ESTUDIANTE = "emaricarib126@ficct.uagrm.edu.bo";
    private static final String CORREO_DOCENTE = "rupertodelgado05@gmail.com";
    private static final String CONTRASENIA_INICIAL = "password";

    private final HashContrasenia hash;
    private final Logger logger;

    public UsuarioSeeder(HashContrasenia hash, Logger logger) {
        this.hash = hash;
        this.logger = logger;
    }

    public void sembrarSiNoExiste() {
        sembrar(CI_ESTUDIANTE, CORREO_ESTUDIANTE, RolSistema.ESTUDIANTE, "Erick", "Blanco");
        sembrar("4915112", "roberthuarachi27@gmail.com", RolSistema.TECNICO, "Matias", "Franco");
        sembrar("52152165", "diufram007@gmail.com", RolSistema.TECNICO, "Matias", "Franco");
        sembrar(CI_DIRECTOR, CORREO_DIRECTOR, RolSistema.DIRECTOR, "Admin", "Director");
        sembrar(CI_DOCENTE, CORREO_DOCENTE, RolSistema.DOCENTE, "Ruperto", "Delgado");
    }

    private void sembrar(String ci, String correo, RolSistema rolSistema, String nombre, String apellido) {
        boolean requiereAsignaciones = debeTenerTodasLasCategoriasYPrioridades(rolSistema);
        List<Categoria> categorias = List.of();
        List<Prioridad> prioridades = List.of();
        if (requiereAsignaciones) {
            categorias = Categoria.listar();
            if (categorias.isEmpty()) {
                throw new IllegalStateException("No se encontraron categorías. Ejecuta CategoriaSeeder primero.");
            }
            prioridades = Prioridad.listar();
            if (prioridades.isEmpty()) {
                throw new IllegalStateException("No se encontraron prioridades. Ejecuta PrioridadSeeder primero.");
            }
        }

        Optional<Usuario> existente = Usuario.buscarPorCorreo(correo);
        Usuario usuario;
        if (existente.isPresent()) {
            usuario = existente.get();
            logger.informar("El usuario " + rolSistema + " ya existe: " + correo);
        } else {
            Rol rol = Rol.buscarPorCodigo(rolSistema.getCodigo()).orElseThrow(() -> new IllegalStateException(
                    "No se encontró el rol " + rolSistema + ". Ejecuta RolSeeder primero."));
            usuario = new Usuario();
            usuario.setRol(rol);
            usuario.setCi(ci);
            usuario.setSesion(rol.isEsInterno());
            usuario.setNombre(nombre);
            usuario.setApellido(apellido);
            usuario.setCorreo(correo);
            usuario.setContrasenia(hash.hashear(CONTRASENIA_INICIAL));
            usuario.setActivo(true);
            usuario = usuario.crear();
            logger.exito("Usuario " + rolSistema + " sembrado: " + correo);
        }
        if (requiereAsignaciones) {
            asociarCategoriasYPrioridades(usuario, categorias, prioridades);
        }
    }

    private boolean debeTenerTodasLasCategoriasYPrioridades(RolSistema rolSistema) {
        return rolSistema == RolSistema.DIRECTOR || rolSistema == RolSistema.TECNICO;
    }

    private void asociarCategoriasYPrioridades(Usuario usuario, List<Categoria> categorias,
            List<Prioridad> prioridades) {
        int categoriasNuevas = 0;
        for (Categoria categoria : categorias) {
            if (UsuarioCategoria.buscarPorId(usuario.getCi(), categoria.getId()).isEmpty()) {
                UsuarioCategoria relacion = new UsuarioCategoria();
                relacion.setUsuarioCi(usuario.getCi());
                relacion.setCategoriaId(categoria.getId());
                relacion.crear();
                categoriasNuevas++;
            }
        }

        int prioridadesNuevas = 0;
        for (Prioridad prioridad : prioridades) {
            if (UsuarioPrioridad.buscarPorId(usuario.getCi(), prioridad.getCodigo()).isEmpty()) {
                UsuarioPrioridad relacion = new UsuarioPrioridad();
                relacion.setUsuarioCi(usuario.getCi());
                relacion.setPrioridadCodigo(prioridad.getCodigo());
                relacion.crear();
                prioridadesNuevas++;
            }
        }

        if (categoriasNuevas > 0 || prioridadesNuevas > 0) {
            logger.informar("Usuario " + usuario.getCorreo() + " asociado a " + categoriasNuevas
                    + " categorías y " + prioridadesNuevas + " prioridades nuevas");
        }
    }
}
