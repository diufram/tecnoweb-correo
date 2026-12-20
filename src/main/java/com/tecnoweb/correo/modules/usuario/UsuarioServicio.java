package com.tecnoweb.correo.modules.usuario;

import com.tecnoweb.correo.core.database.Db;
import com.tecnoweb.correo.core.errores.ErrorAplicacion;
import com.tecnoweb.correo.core.models.Rol;
import com.tecnoweb.correo.core.models.Usuario;
import com.tecnoweb.correo.core.seguridad.HashContrasenia;
import com.tecnoweb.correo.core.seguridad.RolSistema;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

public class UsuarioServicio {
    private static final Set<RolSistema> ROLES_DE_AUTORREGISTRO =
            EnumSet.of(RolSistema.DOCENTE, RolSistema.ESTUDIANTE, RolSistema.VISITANTE);

    private final HashContrasenia hash;

    public UsuarioServicio(HashContrasenia hash) {
        this.hash = hash;
    }

    public Usuario registrarSolicitante(String rolCodigo, String ci, String nombre, String apellido, String contrasenia,
            String correoRemitente) {
        return Db.transaccion(() -> {
            Rol rol = buscarRolDeAutorregistro(rolCodigo);
            exigirCorreoLibre(correoRemitente);
            exigirCiLibre(ci);
            return crear(rol, ci, nombre, apellido, correoRemitente, contrasenia);
        });
    }

    public Usuario registrarTecnico(String ci, String nombre, String apellido, String correo, String contrasenia) {
        return Db.transaccion(() -> {
            exigirCorreoLibre(correo);
            exigirCiLibre(ci);
            return crear(buscarRol(RolSistema.TECNICO), ci, nombre, apellido, correo, contrasenia);
        });
    }

    public List<Usuario> listar() {
        return Usuario.listar();
    }

    public Usuario mostrar(String ci) {
        return buscarUsuario(ci);
    }

    public Usuario actualizar(String ci, String nombre, String apellido, String correo, String contrasenia,
            Boolean activo) {
        return Db.transaccion(() -> {
            Usuario usuario = buscarUsuario(ci);
            if (correo != null && !correo.equalsIgnoreCase(usuario.getCorreo())) {
                exigirCorreoLibre(correo);
                usuario.setCorreo(correo);
            }
            if (nombre != null) {
                usuario.setNombre(nombre);
            }
            if (apellido != null) {
                usuario.setApellido(apellido);
            }
            if (contrasenia != null) {
                usuario.setContrasenia(hash.hashear(contrasenia));
            }
            if (activo != null) {
                usuario.setActivo(activo);
            }
            return usuario.actualizar();
        });
    }

    public Usuario desactivar(String ci) {
        return Db.transaccion(() -> {
            Usuario usuario = buscarUsuario(ci);
            usuario.setActivo(false);
            return usuario.actualizar();
        });
    }

    public List<Rol> listarRoles() {
        return Rol.listar();
    }

    private Usuario crear(Rol rol, String ci, String nombre, String apellido, String correo, String contrasenia) {
        Usuario usuario = new Usuario();
        usuario.setRol(rol);
        usuario.setCi(ci);
        usuario.setSesion(rol.isEsInterno());
        usuario.setNombre(nombre);
        usuario.setApellido(apellido);
        usuario.setCorreo(correo);
        usuario.setContrasenia(hash.hashear(contrasenia));
        usuario.setActivo(true);
        return usuario.crear();
    }

    private Usuario buscarUsuario(String ci) {
        return Usuario.buscarPorCi(ci)
                .orElseThrow(() -> new ErrorAplicacion("No existe un usuario con CI " + ci + "."));
    }

    private void exigirCorreoLibre(String correo) {
        if (Usuario.existePorCorreo(correo)) {
            throw new ErrorAplicacion("El correo '" + correo + "' ya está registrado.");
        }
    }

    private void exigirCiLibre(String ci) {
        if (Usuario.existePorCi(ci)) {
            throw new ErrorAplicacion("El CI '" + ci + "' ya está registrado.");
        }
    }

    private Rol buscarRol(RolSistema rolSistema) {
        return Rol.buscarPorNombre(rolSistema.name())
                .orElseThrow(() -> new IllegalStateException("No existe el rol " + rolSistema
                        + " en la base de datos. Ejecuta el comando seed."));
    }

    private Rol buscarRolDeAutorregistro(String rolCodigo) {
        return Rol.buscarPorCodigo(rolCodigo)
                .filter(rol -> esDeAutorregistro(rol.getNombre()))
                .orElseThrow(() -> new ErrorAplicacion("El rol '" + rolCodigo + "' no es válido. Puedes registrarte como: "
                        + describirRolesDeAutorregistro() + "."));
    }

    private boolean esDeAutorregistro(String nombreDeRol) {
        return ROLES_DE_AUTORREGISTRO.stream().anyMatch(rol -> rol.name().equalsIgnoreCase(nombreDeRol));
    }

    private String describirRolesDeAutorregistro() {
        return Rol.listar().stream()
                .filter(rol -> esDeAutorregistro(rol.getNombre()))
                .map(rol -> rol.getNombre() + " (" + rol.getCodigo() + ")")
                .collect(Collectors.joining(", "));
    }
}
