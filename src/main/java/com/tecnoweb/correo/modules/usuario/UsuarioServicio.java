package com.tecnoweb.correo.modules.usuario;

import com.tecnoweb.correo.core.dto.Limites;
import com.tecnoweb.correo.modules.rol.RolSistema;
import com.tecnoweb.correo.core.comandos.ErrorComando;
import com.tecnoweb.correo.core.dto.ComandoDTO;
import com.tecnoweb.correo.core.dto.RespuestaDTO;
import com.tecnoweb.correo.core.database.models.Usuario;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class UsuarioServicio {
    private static final List<RolSistema> ROLES_SOLICITANTE = List.of(RolSistema.DOCENTE, RolSistema.ESTUDIANTE);
    private static final String[] ENCABEZADO = { "Id", "Nombre", "Apellido", "Correo", "Rol", "Activo" };

    private final UsuarioRepositorio repositorio;

    public UsuarioServicio(UsuarioRepositorio repositorio) {
        this.repositorio = repositorio;
    }

    public void verificarAcceso(String remitente, String... roles) {
        if (!repositorio.tieneRol(remitente, roles)) {
            throw new ErrorComando("No tienes permiso para ejecutar este comando.");
        }
    }

    public RespuestaDTO registrarTecnico(ComandoDTO comando) {
        comando.verificarCantidad(4);
        String nombre = comando.campo(0, "nombre").texto(Limites.NOMBRE_PERSONA_MIN, Limites.NOMBRE_PERSONA_MAX);
        String apellido = comando.campo(1, "apellido").texto(Limites.NOMBRE_PERSONA_MIN, Limites.NOMBRE_PERSONA_MAX);
        String correo = comando.campo(2, "correo").correo();
        String contrasenia = comando.campo(3, "contrasenia").texto(Limites.CONTRASENIA_MIN, Limites.CONTRASENIA_MAX);
        if (repositorio.buscarPorCorreo(correo).isPresent()) {
            throw new ErrorComando("El correo '" + correo + "' ya está registrado.");
        }

        Usuario usuario = new Usuario();
        usuario.setRol(RolSistema.TECNICO.comoRol());
        usuario.setNombre(nombre);
        usuario.setApellido(apellido);
        usuario.setCorreo(correo);
        usuario.setContrasenia(contrasenia);
        usuario.setActivo(true);
        return armarRespuesta("Técnico Registrado", List.of(repositorio.crear(usuario)));
    }

    public RespuestaDTO registrarSolicitante(ComandoDTO comando) {
        comando.verificarCantidad(4);
        long idRol = comando.campo(0, "rol_id").entero();
        String nombre = comando.campo(1, "nombre").texto(Limites.NOMBRE_PERSONA_MIN, Limites.NOMBRE_PERSONA_MAX);
        String apellido = comando.campo(2, "apellido").texto(Limites.NOMBRE_PERSONA_MIN, Limites.NOMBRE_PERSONA_MAX);
        String contrasenia = comando.campo(3, "contrasenia").texto(Limites.CONTRASENIA_MIN, Limites.CONTRASENIA_MAX);
        RolSistema rol = ROLES_SOLICITANTE.stream()
                .filter(candidato -> candidato.getId() == idRol)
                .findFirst()
                .orElseThrow(() -> new ErrorComando("El rol " + idRol
                        + " no es válido. Solo puedes registrarte como DOCENTE ("
                        + RolSistema.DOCENTE.getId() + ") o ESTUDIANTE (" + RolSistema.ESTUDIANTE.getId() + ")."));
        String correo = comando.getRemitente();
        if (repositorio.buscarPorCorreo(correo).isPresent()) {
            throw new ErrorComando("El correo '" + correo + "' ya está registrado.");
        }

        Usuario usuario = new Usuario();
        usuario.setRol(rol.comoRol());
        usuario.setNombre(nombre);
        usuario.setApellido(apellido);
        usuario.setCorreo(correo);
        usuario.setContrasenia(contrasenia);
        usuario.setActivo(true);
        return armarRespuesta("Solicitante Registrado", List.of(repositorio.crear(usuario)));
    }

    public RespuestaDTO listar(ComandoDTO comando) {
        comando.verificarCantidad(0);
        return armarRespuesta("Usuarios", repositorio.listar());
    }

    public RespuestaDTO mostrar(ComandoDTO comando) {
        comando.verificarCantidad(1);
        long id = comando.campo(0, "usuario_id").entero();
        Usuario usuario = repositorio.buscarPorId(id)
                .orElseThrow(() -> new ErrorComando("No se encontró el usuario con id " + id + "."));
        return armarRespuesta("Usuario " + id, List.of(usuario));
    }

    public RespuestaDTO actualizar(ComandoDTO comando) {
        comando.verificarCantidad(6);
        long id = comando.campo(0, "usuario_id").entero();
        Optional<String> nombre = comando.campo(1, "nombre").opcional().texto(Limites.NOMBRE_PERSONA_MIN, Limites.NOMBRE_PERSONA_MAX);
        Optional<String> apellido = comando.campo(2, "apellido").opcional().texto(Limites.NOMBRE_PERSONA_MIN, Limites.NOMBRE_PERSONA_MAX);
        Optional<String> correo = comando.campo(3, "correo").opcional().correo();
        Optional<String> contrasenia = comando.campo(4, "contrasenia").opcional().texto(Limites.CONTRASENIA_MIN, Limites.CONTRASENIA_MAX);
        Optional<Boolean> activo = comando.campo(5, "activo").opcional().booleano();
        if (nombre.isEmpty() && apellido.isEmpty() && correo.isEmpty() && contrasenia.isEmpty() && activo.isEmpty()) {
            throw new ErrorComando("Indica al menos un campo para actualizar.");
        }
        Usuario usuario = repositorio.buscarPorId(id)
                .orElseThrow(() -> new ErrorComando("No se encontró el usuario con id " + id + "."));

        if (correo.isPresent()) {
            boolean ocupado = repositorio.buscarPorCorreo(correo.get())
                    .filter(otro -> !otro.getId().equals(id))
                    .isPresent();
            if (ocupado) {
                throw new ErrorComando("El correo '" + correo.get() + "' ya está registrado.");
            }
            usuario.setCorreo(correo.get());
        }
        nombre.ifPresent(usuario::setNombre);
        apellido.ifPresent(usuario::setApellido);
        contrasenia.ifPresent(usuario::setContrasenia);
        if (activo.isPresent()) {
            usuario.setActivo(activo.get());
        }
        repositorio.actualizar(usuario);
        return armarRespuesta("Usuario Actualizado", List.of(usuario));
    }

    public RespuestaDTO desactivar(ComandoDTO comando) {
        comando.verificarCantidad(1);
        long id = comando.campo(0, "usuario_id").entero();
        Usuario usuario = repositorio.buscarPorId(id)
                .orElseThrow(() -> new ErrorComando("No se encontró el usuario con id " + id + "."));

        repositorio.desactivar(id);
        usuario.setActivo(false);
        return armarRespuesta("Usuario Desactivado", List.of(usuario));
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
