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
import com.tecnoweb.correo.core.dto.RespuestaDTO;
import com.tecnoweb.correo.core.db.modelos.Rol;
import com.tecnoweb.correo.core.db.modelos.Usuario;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;

/** Reglas de negocio del CU1: gestión de usuarios (ver {@code docs/CU01 - Gestión de Usuarios.md}). */
public class UsuarioServicio extends ServicioComandos implements ProveedorRoles {

    static final String ROL_DIRECTOR = "DIRECTOR";
    private static final Set<String> ROLES_AUTORREGISTRO = Set.of("DOCENTE", "ESTUDIANTE");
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
                Comando.de("REGISTRAR_USUARIO")
                        .acceso(Acceso.PUBLICO)
                        .campo("rol", TipoCampo.TEXTO).obligatorio()
                        .campo("nombre", TipoCampo.TEXTO).obligatorio()
                        .campo("apellido", TipoCampo.TEXTO).obligatorio()
                        .campo("correo", TipoCampo.CORREO)
                        .campo("contrasenia", TipoCampo.TEXTO).obligatorio()
                        .ejecuta(this::registrar),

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

    /** {@code REGISTRAR_USUARIO}: autorregistro público de un docente o estudiante, o alta hecha por un Director. */
    public RespuestaDTO registrar(Solicitud solicitud) {
        Parametros parametros = solicitud.parametros();
        boolean esDirector = rolActivoDe(solicitud.remitente()).filter(ROL_DIRECTOR::equals).isPresent();

        Rol rol = buscarRol(parametros.texto("rol"));
        if (!esDirector && !ROLES_AUTORREGISTRO.contains(rol.getNombre())) {
            throw new ReglaNegocioError("Solo puedes registrarte como DOCENTE o ESTUDIANTE.");
        }
        String correo = resolverCorreoNuevo(parametros, solicitud.remitente(), esDirector);
        validarCorreoLibre(correo, null);

        Usuario usuario = new Usuario();
        usuario.setRol(rol);
        usuario.setNombre(parametros.texto("nombre"));
        usuario.setApellido(parametros.texto("apellido"));
        usuario.setCorreo(correo);
        usuario.setContrasenia(parametros.texto("contrasenia"));
        usuario.setActivo(true);
        return tabla("Usuario Registrado", List.of(repositorio.guardar(usuario)));
    }

    /** {@code LISTAR_USUARIO[*]} con los filtros opcionales {@code rol} y {@code activo}. */
    public RespuestaDTO listar(Solicitud solicitud) {
        String nombreRol = solicitud.parametros().texto("rol");
        if (nombreRol != null) {
            buscarRol(nombreRol);
        }
        return tabla("Usuarios", repositorio.listar(nombreRol, solicitud.parametros().booleano("activo")));
    }

    /** {@code MOSTRAR_USUARIO[id]} */
    public RespuestaDTO mostrar(Solicitud solicitud) {
        long id = solicitud.parametros().entero("id");
        return tabla("Usuario " + id, List.of(buscarUsuario(id)));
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
        return tabla("Usuario Actualizado", List.of(repositorio.guardar(usuario)));
    }

    /** {@code DESACTIVAR_USUARIO[id]}: borrado lógico, la fila se conserva con {@code activo = false}. */
    public RespuestaDTO desactivar(Solicitud solicitud) {
        Usuario usuario = buscarUsuario(solicitud.parametros().entero("id"));
        cambiarActivo(usuario, false, solicitud.remitente());
        return tabla("Usuario Desactivado", List.of(repositorio.guardar(usuario)));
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

    private String resolverCorreoNuevo(Parametros parametros, String remitente, boolean esDirector) {
        String correoIndicado = parametros.texto("correo");
        if (esDirector) {
            if (correoIndicado == null) {
                throw new ReglaNegocioError("El campo 'correo' es obligatorio.");
            }
            return correoIndicado;
        }
        if (correoIndicado != null && !correoIndicado.equalsIgnoreCase(remitente)) {
            throw new ReglaNegocioError("Solo puedes registrarte con tu propio correo.");
        }
        return remitente;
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

    private static RespuestaDTO tabla(String titulo, List<Usuario> usuarios) {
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
