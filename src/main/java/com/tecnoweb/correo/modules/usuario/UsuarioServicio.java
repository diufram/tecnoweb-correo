package com.tecnoweb.correo.modules.usuario;

import com.tecnoweb.correo.core.database.Db;
import com.tecnoweb.correo.core.errores.ErrorAplicacion;
import com.tecnoweb.correo.core.models.Categoria;
import com.tecnoweb.correo.core.models.Prioridad;
import com.tecnoweb.correo.core.models.Rol;
import com.tecnoweb.correo.core.models.Ticket;
import com.tecnoweb.correo.core.models.Usuario;
import com.tecnoweb.correo.core.models.UsuarioCategoria;
import com.tecnoweb.correo.core.models.UsuarioPrioridad;
import com.tecnoweb.correo.core.seguridad.RolSistema;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

public class UsuarioServicio {
    public record Pagina(List<Usuario> usuarios, long total, int pagina, int limite) {
        public long totalPaginas() {
            return Math.max(1, (total + limite - 1) / limite);
        }
    }

    public record Competencias(List<UsuarioCategoria> categorias, List<UsuarioPrioridad> prioridades) {
    }

    public record DatosActualizacion(String nombre, String apellido, String correo, String rol, Boolean activo,
            boolean reiniciarContrasenia, List<Long> categoriaIds, List<String> prioridadCodigos) {
    }

    public Pagina listar(Usuario.Filtro filtro, int pagina, int limite) {
        long total = Usuario.contarFiltrado(filtro);
        List<Usuario> usuarios = Usuario.listarFiltrado(filtro, limite, (pagina - 1) * limite);
        return new Pagina(usuarios, total, pagina, limite);
    }

    public Usuario remitente(String correo) {
        return Usuario.buscarPorCorreo(correo)
                .orElseThrow(() -> new ErrorAplicacion("El remitente no está registrado."));
    }

    public Usuario mostrar(String ci) {
        return buscarUsuario(ci);
    }

    public Competencias competenciasDe(String ci) {
        return new Competencias(UsuarioCategoria.listarPorUsuario(ci), UsuarioPrioridad.listarPorUsuario(ci));
    }

    public Usuario insertar(String ci, String nombre, String apellido, String correo, String nombreDeRol,
            List<Long> categoriaIds, List<String> prioridadCodigos) {
        return Db.transaccion(() -> {
            Rol rol = buscarRol(nombreDeRol);
            exigirCiLibre(ci);
            exigirCorreoLibre(correo);
            exigirCompetenciasPermitidas(rol, categoriaIds, prioridadCodigos);
            exigirCompetenciasValidas(categoriaIds, prioridadCodigos);
            Usuario usuario = new Usuario();
            usuario.setCi(ci);
            usuario.setNombre(nombre);
            usuario.setApellido(apellido);
            usuario.setCorreo(correo);
            usuario.setActivo(true);
            aplicarRol(usuario, rol);
            Usuario creado = usuario.crear();
            reemplazarCategorias(ci, categoriaIds);
            reemplazarPrioridades(ci, prioridadCodigos);
            return creado;
        });
    }

    public Usuario actualizar(String ci, DatosActualizacion datos, String correoRemitente) {
        return Db.transaccion(() -> {
            Usuario usuario = buscarUsuario(ci);
            Rol rolActual = usuario.getRol();
            Rol rolNuevo = datos.rol() == null ? rolActual : buscarRol(datos.rol());
            boolean cambiaRol = !rolNuevo.getCodigo().equals(rolActual.getCodigo());

            if (datos.correo() != null && !datos.correo().equalsIgnoreCase(usuario.getCorreo())) {
                exigirCorreoLibre(datos.correo());
                usuario.setCorreo(datos.correo());
            }
            exigirCompetenciasPermitidas(rolNuevo, datos.categoriaIds(), datos.prioridadCodigos());
            exigirCompetenciasValidas(datos.categoriaIds(), datos.prioridadCodigos());

            boolean dejaDeSerDirectorActivo = usuario.isActivo() && esDirector(rolActual)
                    && (cambiaRol && !esDirector(rolNuevo) || Boolean.FALSE.equals(datos.activo()));
            if (dejaDeSerDirectorActivo) {
                exigirDirectorRestante(usuario, correoRemitente);
            }
            if (usuario.isActivo() && Boolean.FALSE.equals(datos.activo())) {
                exigirSinTicketsAbiertos(usuario);
            }

            if (datos.nombre() != null) {
                usuario.setNombre(datos.nombre());
            }
            if (datos.apellido() != null) {
                usuario.setApellido(datos.apellido());
            }
            if (datos.activo() != null) {
                usuario.setActivo(datos.activo());
            }
            if (cambiaRol) {
                boolean cambiaTipo = rolNuevo.isEsInterno() != rolActual.isEsInterno();
                usuario.setRol(rolNuevo);
                if (cambiaTipo) {
                    aplicarRol(usuario, rolNuevo);
                }
                if (!permiteCompetencias(rolNuevo)) {
                    reemplazarCategorias(ci, List.of());
                    reemplazarPrioridades(ci, List.of());
                }
            }
            if (datos.reiniciarContrasenia()) {
                usuario.setContrasenia(rolNuevo.isEsInterno() ? "" : null);
            }
            Usuario actualizado = usuario.actualizar();
            reemplazarCategorias(ci, datos.categoriaIds());
            reemplazarPrioridades(ci, datos.prioridadCodigos());
            return actualizado;
        });
    }

    public Usuario desactivar(String ci, String correoRemitente) {
        return Db.transaccion(() -> {
            Usuario usuario = buscarUsuario(ci);
            if (!usuario.isActivo()) {
                return usuario;
            }
            if (esDirector(usuario.getRol())) {
                exigirDirectorRestante(usuario, correoRemitente);
            }
            exigirSinTicketsAbiertos(usuario);
            usuario.setActivo(false);
            return usuario.actualizar();
        });
    }

    public List<Rol> listarRoles() {
        return Rol.listar();
    }

    private void aplicarRol(Usuario usuario, Rol rol) {
        usuario.setRol(rol);
        usuario.setSesion(rol.isEsInterno());
        usuario.setContrasenia(rol.isEsInterno() ? "" : null);
    }

    private void exigirDirectorRestante(Usuario usuario, String correoRemitente) {
        if (usuario.getCorreo().equalsIgnoreCase(correoRemitente)) {
            throw new ErrorAplicacion("Un director no puede desactivarse a sí mismo ni quitarse su rol (RN-05).");
        }
        if (Usuario.contarActivosPorRol(usuario.getRolCodigo()) <= 1) {
            throw new ErrorAplicacion("El sistema no puede quedar sin ningún director activo (RN-05).");
        }
    }

    private void exigirSinTicketsAbiertos(Usuario usuario) {
        if (!RolSistema.TECNICO.name().equalsIgnoreCase(usuario.getRol().getNombre())) {
            return;
        }
        List<Ticket> abiertos = Ticket.listarAbiertosDeTecnico(usuario.getCi());
        if (!abiertos.isEmpty()) {
            throw new ErrorAplicacion("El técnico tiene tickets abiertos: "
                    + abiertos.stream().map(Ticket::getCodigo).collect(Collectors.joining(", "))
                    + ". Reasígnalos antes de desactivarlo (RN-06).");
        }
    }

    private void exigirCompetenciasPermitidas(Rol rol, List<Long> categoriaIds, List<String> prioridadCodigos) {
        boolean envia = categoriaIds != null && !categoriaIds.isEmpty()
                || prioridadCodigos != null && !prioridadCodigos.isEmpty();
        if (envia && !permiteCompetencias(rol)) {
            throw new ErrorAplicacion("Las categorías y prioridades solo se asignan a usuarios con rol interno, no a "
                    + rol.getNombre() + " (RN-07).");
        }
    }

    private void exigirCompetenciasValidas(List<Long> categoriaIds, List<String> prioridadCodigos) {
        List<String> rechazadas = new ArrayList<>();
        if (categoriaIds != null) {
            for (Long id : new LinkedHashSet<>(categoriaIds)) {
                if (Categoria.buscarPorId(id).filter(Categoria::isActivo).isEmpty()) {
                    rechazadas.add("categoría " + id);
                }
            }
        }
        if (prioridadCodigos != null) {
            for (String codigo : new LinkedHashSet<>(prioridadCodigos)) {
                if (Prioridad.buscarPorCodigo(codigo).filter(Prioridad::isActivo).isEmpty()) {
                    rechazadas.add("prioridad " + codigo);
                }
            }
        }
        if (!rechazadas.isEmpty()) {
            throw new ErrorAplicacion("No se guardó nada: no existen o están inactivas: "
                    + String.join(", ", rechazadas) + " (RN-07).");
        }
    }

    private void reemplazarCategorias(String ci, List<Long> ids) {
        if (ids == null) {
            return;
        }
        Set<Long> deseadas = new LinkedHashSet<>(ids);
        Set<Long> actuales = new LinkedHashSet<>();
        for (UsuarioCategoria existente : UsuarioCategoria.listarPorUsuario(ci)) {
            actuales.add(existente.getCategoriaId());
            if (!deseadas.contains(existente.getCategoriaId())) {
                existente.eliminar();
            }
        }
        for (Long id : deseadas) {
            if (!actuales.contains(id)) {
                UsuarioCategoria nueva = new UsuarioCategoria();
                nueva.setUsuarioCi(ci);
                nueva.setCategoriaId(id);
                nueva.crear();
            }
        }
    }

    private void reemplazarPrioridades(String ci, List<String> codigos) {
        if (codigos == null) {
            return;
        }
        Set<String> deseadas = new LinkedHashSet<>(codigos);
        Set<String> actuales = new LinkedHashSet<>();
        for (UsuarioPrioridad existente : UsuarioPrioridad.listarPorUsuario(ci)) {
            actuales.add(existente.getPrioridadCodigo());
            if (!deseadas.contains(existente.getPrioridadCodigo())) {
                existente.eliminar();
            }
        }
        for (String codigo : deseadas) {
            if (!actuales.contains(codigo)) {
                UsuarioPrioridad nueva = new UsuarioPrioridad();
                nueva.setUsuarioCi(ci);
                nueva.setPrioridadCodigo(codigo);
                nueva.crear();
            }
        }
    }

    private boolean permiteCompetencias(Rol rol) {
        return rol.isEsInterno();
    }

    private boolean esDirector(Rol rol) {
        return RolSistema.DIRECTOR.name().equalsIgnoreCase(rol.getNombre());
    }

    private Usuario buscarUsuario(String ci) {
        return Usuario.buscarPorCi(ci)
                .orElseThrow(() -> new ErrorAplicacion("No existe un usuario con CI " + ci + "."));
    }

    private void exigirCorreoLibre(String correo) {
        Usuario.buscarPorCorreo(correo).ifPresent(existente -> {
            throw new ErrorAplicacion("El correo '" + correo + "' ya está registrado por el usuario con CI "
                    + existente.getCi() + " (RN-03).");
        });
    }

    private void exigirCiLibre(String ci) {
        if (Usuario.existePorCi(ci)) {
            throw new ErrorAplicacion("El CI '" + ci + "' ya está registrado (RN-03). Usuario existente: CI " + ci + ".");
        }
    }

    private Rol buscarRol(String nombre) {
        return Rol.buscarPorNombre(nombre.toUpperCase())
                .orElseThrow(() -> new ErrorAplicacion("El rol '" + nombre
                        + "' no existe. Usa LIST_ROL[] para ver los roles."));
    }
}
