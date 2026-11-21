package com.tecnoweb.correo.modules.usuario;

import com.tecnoweb.correo.core.comandos.Acceso;
import com.tecnoweb.correo.core.comandos.Comando;
import com.tecnoweb.correo.core.comandos.ProveedorRoles;
import com.tecnoweb.correo.core.comandos.ServicioComandos;
import com.tecnoweb.correo.core.comandos.Solicitud;
import com.tecnoweb.correo.core.validacion.Parametros;
import com.tecnoweb.correo.core.validacion.ReglaNegocioError;
import com.tecnoweb.correo.core.validacion.TipoCampo;
import com.tecnoweb.correo.modules.rol.RolServicio;
import com.tecnoweb.correo.modules.rol.RolSistema;
import com.tecnoweb.correo.core.dto.RespuestaDTO;
import com.tecnoweb.correo.core.database.models.Rol;
import com.tecnoweb.correo.core.database.models.Usuario;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/** Reglas de negocio del CU1: gestión de usuarios (ver {@code docs/CU01 - Gestión de Usuarios.md}). */
public class UsuarioServicio extends ServicioComandos implements ProveedorRoles {

    static final String ROL_DIRECTOR = "DIRECTOR";
    private static final List<RolSistema> ROLES_SOLICITANTE = List.of(RolSistema.DOCENTE, RolSistema.ESTUDIANTE);
    private static final String[] ENCABEZADO = {"Id", "Nombre", "Apellido", "Correo", "Rol", "Activo"};

    private final UsuarioRepositorio repositorio;
    private final RolServicio rolServicio;

    public UsuarioServicio(UsuarioRepositorio repositorio, RolServicio rolServicio) {
        this.repositorio = repositorio;
        this.rolServicio = rolServicio;
    }

    /** Comandos del CU1: gestión de usuarios y consulta de roles. */
    @Override
    public List<Comando> comandos() {
        Acceso soloDirector = Acceso.roles(ROL_DIRECTOR);
        return List.of(
                Comando.de("REGISTRAR_TECNICO")
                        .acceso(soloDirector)
                        .campo("nombre", TipoCampo.TEXTO).obligatorio()
                        .campo("apellido", TipoCampo.TEXTO).obligatorio()
                        .campo("correo", TipoCampo.CORREO).obligatorio()
                        .campo("contrasenia", TipoCampo.TEXTO).obligatorio()
                        .ejecuta(this::registrarTecnico),

                Comando.de("REGISTRAR_SOLICITANTE")
                        .acceso(Acceso.PUBLICO)
                        .campo("rol", TipoCampo.TEXTO).obligatorio()
                        .campo("nombre", TipoCampo.TEXTO).obligatorio()
                        .campo("apellido", TipoCampo.TEXTO).obligatorio()
                        .campo("contrasenia", TipoCampo.TEXTO).obligatorio()
                        .ejecuta(this::registrarSolicitante),

                Comando.de("LISTAR_USUARIO")
                        .acceso(soloDirector)
                        .campo("rol", TipoCampo.TEXTO)
                        .campo("activo", TipoCampo.BOOLEANO)
                        .ejecuta(this::listar),

                Comando.de("MOSTRAR_USUARIO")
                        .acceso(soloDirector)
                        .campo("id", TipoCampo.ENTERO).obligatorio()
                        .ejecuta(this::mostrar),

                Comando.de("ACTUALIZAR_USUARIO")
                        .acceso(soloDirector)
                        .campo("id", TipoCampo.ENTERO).obligatorio()
                        .campo("rol", TipoCampo.TEXTO)
                        .campo("nombre", TipoCampo.TEXTO)
                        .campo("apellido", TipoCampo.TEXTO)
                        .campo("correo", TipoCampo.CORREO)
                        .campo("contrasenia", TipoCampo.TEXTO)
                        .campo("activo", TipoCampo.BOOLEANO)
                        .ejecuta(this::actualizar),

                Comando.de("DESACTIVAR_USUARIO")
                        .acceso(soloDirector)
                        .campo("id", TipoCampo.ENTERO).obligatorio()
                        .ejecuta(this::desactivar),

                Comando.de("LISTAR_ROL")
                        .acceso(soloDirector)
                        .ejecuta(rolServicio::listar));
    }

    @Override
    public Optional<String> rolActivoDe(String correo) {
        if (correo == null || correo.isBlank()) {
            return Optional.empty();
        }
        return repositorio.buscarPorCorreo(correo.trim())
                .filter(Usuario::isActivo)
                .map(usuario -> usuario.getRol().getNombre());
    }

    /** {@code REGISTRAR_TECNICO}: solo el Director; el usuario queda con el rol TECNICO. */
    public RespuestaDTO registrarTecnico(Solicitud solicitud) {
        Parametros parametros = solicitud.parametros();
        String correo = parametros.texto("correo");
        if (repositorio.buscarPorCorreo(correo).isPresent()) {
            throw new ReglaNegocioError("El correo '" + correo + "' ya está registrado.");
        }
        Usuario usuario = repositorio.guardar(nuevoUsuario(RolSistema.TECNICO, parametros, correo));
        return armarRespuesta("Técnico Registrado", List.of(usuario));
    }

    /** {@code REGISTRAR_SOLICITANTE}: público; un docente o estudiante se registra con el correo desde el que escribe. */
    public RespuestaDTO registrarSolicitante(Solicitud solicitud) {
        Parametros parametros = solicitud.parametros();
        RolSistema rol = rolSolicitante(parametros.texto("rol"));
        String correo = solicitud.remitente();
        if (repositorio.buscarPorCorreo(correo).isPresent()) {
            throw new ReglaNegocioError("El correo '" + correo + "' ya está registrado.");
        }
        Usuario usuario = repositorio.guardar(nuevoUsuario(rol, parametros, correo));
        return armarRespuesta("Solicitante Registrado", List.of(usuario));
    }

    /** {@code LISTAR_USUARIO[*]} con los filtros opcionales {@code rol} y {@code activo}. */
    public RespuestaDTO listar(Solicitud solicitud) {
        String nombreRol = solicitud.parametros().texto("rol");
        if (nombreRol != null) {
            buscarRol(nombreRol);
        }
        return armarRespuesta("Usuarios", repositorio.listar(nombreRol, solicitud.parametros().booleano("activo")));
    }

    /** {@code MOSTRAR_USUARIO[id]} */
    public RespuestaDTO mostrar(Solicitud solicitud) {
        long id = solicitud.parametros().entero("id");
        return armarRespuesta("Usuario " + id, List.of(buscarUsuario(id)));
    }

    /** {@code ACTUALIZAR_USUARIO[id, ...]} */
    public RespuestaDTO actualizar(Solicitud solicitud) {
        Parametros parametros = solicitud.parametros();
        Usuario usuario = buscarUsuario(parametros.entero("id"));
        if (parametros.cantidad() == 1) {
            throw new ReglaNegocioError("Indica al menos un campo para actualizar.");
        }

        if (parametros.tiene("rol")) {
            cambiarRol(usuario, buscarRol(parametros.texto("rol")));
        }
        if (parametros.tiene("correo")) {
            validarCorreoLibre(parametros.texto("correo"), usuario.getId());
            usuario.setCorreo(parametros.texto("correo"));
        }
        aplicarDatosPersonales(usuario, parametros);
        if (parametros.tiene("activo")) {
            cambiarActivo(usuario, parametros.booleano("activo"), solicitud.remitente());
        }
        return armarRespuesta("Usuario Actualizado", List.of(repositorio.guardar(usuario)));
    }

    /** {@code DESACTIVAR_USUARIO[id]}: borrado lógico, la fila se conserva con {@code activo = false}. */
    public RespuestaDTO desactivar(Solicitud solicitud) {
        Usuario usuario = buscarUsuario(solicitud.parametros().entero("id"));
        cambiarActivo(usuario, false, solicitud.remitente());
        return armarRespuesta("Usuario Desactivado", List.of(repositorio.guardar(usuario)));
    }

    private static void aplicarDatosPersonales(Usuario usuario, Parametros parametros) {
        if (parametros.tiene("nombre")) {
            usuario.setNombre(parametros.texto("nombre"));
        }
        if (parametros.tiene("apellido")) {
            usuario.setApellido(parametros.texto("apellido"));
        }
        if (parametros.tiene("contrasenia")) {
            usuario.setContrasenia(parametros.texto("contrasenia"));
        }
    }

    private static RolSistema rolSolicitante(String nombreRol) {
        return ROLES_SOLICITANTE.stream()
                .filter(rol -> rol.name().equalsIgnoreCase(nombreRol))
                .findFirst()
                .orElseThrow(() -> new ReglaNegocioError("El rol '" + nombreRol
                        + "' no es válido. Solo puedes registrarte como DOCENTE o ESTUDIANTE."));
    }

    private static Usuario nuevoUsuario(RolSistema rol, Parametros parametros, String correo) {
        Usuario usuario = new Usuario();
        usuario.setRol(rol.comoRol());
        usuario.setNombre(parametros.texto("nombre"));
        usuario.setApellido(parametros.texto("apellido"));
        usuario.setCorreo(correo);
        usuario.setContrasenia(parametros.texto("contrasenia"));
        usuario.setActivo(true);
        return usuario;
    }

    private void validarCorreoLibre(String correo, Long idUsuarioActual) {
        boolean ocupado = repositorio.buscarPorCorreo(correo)
                .filter(existente -> !existente.getId().equals(idUsuarioActual))
                .isPresent();
        if (ocupado) {
            throw new ReglaNegocioError("El correo '" + correo + "' ya está registrado.");
        }
    }

    private void cambiarRol(Usuario usuario, Rol nuevoRol) {
        if (nuevoRol.getId().equals(usuario.getRol().getId())) {
            return;
        }
        if (repositorio.tieneAsignacionesActivas(usuario.getId())) {
            throw new ReglaNegocioError("No puedes cambiar el rol de un usuario con tickets asignados.");
        }
        validarNoQuedarSinDirectores(usuario);
        usuario.setRol(nuevoRol);
    }

    private void cambiarActivo(Usuario usuario, boolean activo, String remitente) {
        if (!activo && usuario.isActivo()) {
            if (usuario.getCorreo().equalsIgnoreCase(remitente)) {
                throw new ReglaNegocioError("No puedes desactivarte a ti mismo.");
            }
            validarNoQuedarSinDirectores(usuario);
        }
        usuario.setActivo(activo);
    }

    private void validarNoQuedarSinDirectores(Usuario usuario) {
        boolean esDirectorActivo = usuario.isActivo() && ROL_DIRECTOR.equals(usuario.getRol().getNombre());
        if (esDirectorActivo && repositorio.contarDirectoresActivos() <= 1) {
            throw new ReglaNegocioError("No puedes dejar el sistema sin Directores activos.");
        }
    }

    private Rol buscarRol(String nombre) {
        return rolServicio.buscarPorNombre(nombre).orElseThrow(() -> new ReglaNegocioError(
                "El rol '" + nombre + "' no existe. Roles válidos: " + String.join(", ", rolServicio.nombres()) + "."));
    }

    private Usuario buscarUsuario(long id) {
        return repositorio.buscarPorId(id)
                .orElseThrow(() -> new ReglaNegocioError("No se encontró el usuario con id " + id + "."));
    }

    private static RespuestaDTO armarRespuesta(String titulo, List<Usuario> usuarios) {
        List<String[]> filas = new ArrayList<>();
        filas.add(ENCABEZADO);
        for (Usuario usuario : usuarios) {
            filas.add(new String[] {
                String.valueOf(usuario.getId()),
                usuario.getNombre(),
                usuario.getApellido(),
                usuario.getCorreo(),
                usuario.getRol().getNombre(),
                usuario.isActivo() ? "sí" : "no"
            });
        }
        return new RespuestaDTO(titulo, filas.toArray(new String[0][]), null);
    }
}
