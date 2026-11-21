package com.tecnoweb.correo.modules.usuario;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.tecnoweb.correo.modules.rol.RolRepositorio;
import com.tecnoweb.correo.modules.rol.RolServicio;
import com.tecnoweb.correo.core.comandos.AnalizadorLexico;
import com.tecnoweb.correo.core.dto.RespuestaDTO;
import com.tecnoweb.correo.core.database.models.Rol;
import com.tecnoweb.correo.core.database.models.Usuario;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class UsuarioServicioTest {

    private static final String DIRECTOR = "director@correo.com";
    private static final String TECNICO = "tecnico@correo.com";

    private RolesEnMemoria roles;
    private UsuariosEnMemoria usuarios;
    private UsuarioServicio servicio;

    @BeforeEach
    void preparar() {
        roles = new RolesEnMemoria();
        usuarios = new UsuariosEnMemoria(roles);
        usuarios.agregar(roles.rol("DIRECTOR"), "Admin", "Director", DIRECTOR, true);
        usuarios.agregar(roles.rol("TECNICO"), "Luis", "Paz", TECNICO, true);

        servicio = new UsuarioServicio(usuarios, new RolServicio(roles));
    }

    private RespuestaDTO ejecutar(String remitente, String comando) {
        return servicio.ejecutar(AnalizadorLexico.leerComando(comando).conRemitente(remitente));
    }

    @Test
    void visitanteSeRegistraComoSolicitanteConSuPropioCorreo() {
        RespuestaDTO respuesta = ejecutar("ana@correo.com",
                "REGISTRAR_SOLICITANTE[rol=\"ESTUDIANTE\", nombre=\"Ana\", apellido=\"Rojas\", contrasenia=\"x\"]");

        assertNull(respuesta.getError());
        assertEquals("Solicitante Registrado", respuesta.getTitulo());
        Usuario creado = usuarios.buscarPorCorreo("ana@correo.com").orElseThrow();
        assertEquals("ESTUDIANTE", creado.getRol().getNombre());
        assertTrue(creado.isActivo());
    }

    @Test
    void elRolDelSolicitanteNoDistingueMayusculas() {
        RespuestaDTO respuesta = ejecutar("luis@correo.com",
                "REGISTRAR_SOLICITANTE[rol=\"docente\", nombre=\"Luis\", apellido=\"Gil\", contrasenia=\"x\"]");

        assertNull(respuesta.getError());
        assertEquals("DOCENTE", usuarios.buscarPorCorreo("luis@correo.com").orElseThrow().getRol().getNombre());
    }

    @Test
    void solicitanteNoPuedeRegistrarseConUnRolInterno() {
        RespuestaDTO respuesta = ejecutar("ana@correo.com",
                "REGISTRAR_SOLICITANTE[rol=\"DIRECTOR\", nombre=\"Ana\", apellido=\"Rojas\", contrasenia=\"x\"]");

        assertTrue(respuesta.getError().startsWith(
                "El rol 'DIRECTOR' no es válido. Solo puedes registrarte como DOCENTE o ESTUDIANTE."));
    }

    @Test
    void solicitanteConCorreoYaRegistradoEsRechazado() {
        RespuestaDTO respuesta = ejecutar(TECNICO,
                "REGISTRAR_SOLICITANTE[rol=\"DOCENTE\", nombre=\"Luis\", apellido=\"Paz\", contrasenia=\"x\"]");

        assertTrue(respuesta.getError().startsWith("El correo 'tecnico@correo.com' ya está registrado."));
    }

    @Test
    void soloElDirectorRegistraTecnicos() {
        String comando = "REGISTRAR_TECNICO[nombre=\"Eva\", apellido=\"Gil\", correo=\"eva@correo.com\", contrasenia=\"x\"]";

        RespuestaDTO comoVisitante = ejecutar("visitante@correo.com", comando);
        RespuestaDTO comoDirector = ejecutar(DIRECTOR, comando);

        assertTrue(comoVisitante.getError().startsWith("No tienes permiso para ejecutar este comando."));
        assertNull(comoDirector.getError());
        assertEquals("Técnico Registrado", comoDirector.getTitulo());
        assertEquals("TECNICO", usuarios.buscarPorCorreo("eva@correo.com").orElseThrow().getRol().getNombre());
    }

    @Test
    void elTecnicoNecesitaSuCorreo() {
        RespuestaDTO respuesta = ejecutar(DIRECTOR,
                "REGISTRAR_TECNICO[nombre=\"Eva\", apellido=\"Gil\", contrasenia=\"x\"]");

        assertTrue(respuesta.getError().startsWith("El campo 'correo' es obligatorio."));
    }

    @Test
    void tecnicoConCorreoYaRegistradoEsRechazado() {
        RespuestaDTO respuesta = ejecutar(DIRECTOR,
                "REGISTRAR_TECNICO[nombre=\"Luis\", apellido=\"Paz\", correo=\"tecnico@correo.com\", contrasenia=\"x\"]");

        assertTrue(respuesta.getError().startsWith("El correo 'tecnico@correo.com' ya está registrado."));
    }

    @Test
    void soloElDirectorListaUsuarios() {
        RespuestaDTO comoTecnico = ejecutar(TECNICO, "LISTAR_USUARIO[*]");
        RespuestaDTO comoDirector = ejecutar(DIRECTOR, "LISTAR_USUARIO[rol=\"TECNICO\"]");

        assertTrue(comoTecnico.getError().startsWith("No tienes permiso para ejecutar este comando."));
        assertNull(comoDirector.getError());
        assertEquals(2, comoDirector.getDatos().length);
        assertEquals("tecnico@correo.com", comoDirector.getDatos()[1][3]);
    }

    @Test
    void mostrarUsuarioInexistenteDevuelveError() {
        RespuestaDTO respuesta = ejecutar(DIRECTOR, "MOSTRAR_USUARIO[id=99]");

        assertTrue(respuesta.getError().startsWith("No se encontró el usuario con id 99."));
    }

    @Test
    void actualizarSinCamposEsRechazado() {
        RespuestaDTO respuesta = ejecutar(DIRECTOR, "ACTUALIZAR_USUARIO[id=2]");

        assertTrue(respuesta.getError().startsWith("Indica al menos un campo para actualizar."));
    }

    @Test
    void actualizarCambiaSoloLosCamposIndicados() {
        RespuestaDTO respuesta = ejecutar(DIRECTOR, "ACTUALIZAR_USUARIO[id=2, apellido=\"Paz Soto\"]");

        assertNull(respuesta.getError());
        Usuario tecnico = usuarios.buscarPorCorreo(TECNICO).orElseThrow();
        assertEquals("Paz Soto", tecnico.getApellido());
        assertEquals("Luis", tecnico.getNombre());
    }

    @Test
    void noSePuedeCambiarElRolDeQuienTieneTicketsAsignados() {
        usuarios.conAsignacionesActivas(Set.of(2L));

        RespuestaDTO respuesta = ejecutar(DIRECTOR, "ACTUALIZAR_USUARIO[id=2, rol=\"DOCENTE\"]");

        assertTrue(respuesta.getError().startsWith("No puedes cambiar el rol de un usuario con tickets asignados."));
        assertEquals("TECNICO", usuarios.buscarPorCorreo(TECNICO).orElseThrow().getRol().getNombre());
    }

    @Test
    void actualizarCorreoOcupadoEsRechazado() {
        RespuestaDTO respuesta = ejecutar(DIRECTOR, "ACTUALIZAR_USUARIO[id=2, correo=\"director@correo.com\"]");

        assertTrue(respuesta.getError().startsWith("El correo 'director@correo.com' ya está registrado."));
    }

    @Test
    void desactivarMarcaActivoEnFalsoSinBorrarLaFila() {
        RespuestaDTO respuesta = ejecutar(DIRECTOR, "DESACTIVAR_USUARIO[id=2]");

        assertNull(respuesta.getError());
        assertFalse(usuarios.buscarPorCorreo(TECNICO).orElseThrow().isActivo());
    }

    @Test
    void unDirectorNoPuedeDesactivarseASiMismo() {
        usuarios.agregar(roles.rol("DIRECTOR"), "Otro", "Director", "otro@correo.com", true);

        RespuestaDTO respuesta = ejecutar(DIRECTOR, "DESACTIVAR_USUARIO[id=1]");

        assertTrue(respuesta.getError().startsWith("No puedes desactivarte a ti mismo."));
    }

    @Test
    void noSePuedeDejarElSistemaSinDirectoresActivos() {
        usuarios.agregar(roles.rol("DIRECTOR"), "Otro", "Director", "otro@correo.com", false);

        RespuestaDTO respuesta = ejecutar("otro@correo.com", "DESACTIVAR_USUARIO[id=1]");

        assertTrue(respuesta.getError().startsWith("No tienes permiso"));
        RespuestaDTO conRolCambiado = ejecutar(DIRECTOR, "ACTUALIZAR_USUARIO[id=1, rol=\"DOCENTE\"]");
        assertTrue(conRolCambiado.getError().startsWith("No puedes dejar el sistema sin Directores activos."));
    }

    @Test
    void usuarioInactivoNoEjecutaComandosDeDirector() {
        usuarios.agregar(roles.rol("DIRECTOR"), "Viejo", "Director", "viejo@correo.com", false);

        RespuestaDTO respuesta = ejecutar("viejo@correo.com", "LISTAR_USUARIO[*]");

        assertTrue(respuesta.getError().startsWith("No tienes permiso para ejecutar este comando."));
    }

    @Test
    void lasRespuestasNuncaIncluyenLaContrasenia() {
        RespuestaDTO respuesta = ejecutar(DIRECTOR, "LISTAR_USUARIO[*]");

        for (String[] fila : respuesta.getDatos()) {
            for (String celda : fila) {
                assertFalse(celda.contains("secreta"));
            }
        }
    }

    /** Roles de prueba sin base de datos. */
    private static final class RolesEnMemoria extends RolRepositorio {

        private final List<Rol> roles = new ArrayList<>();

        RolesEnMemoria() {
            super(() -> {
                throw new IllegalStateException("No debe usar la base de datos");
            });
            for (String nombre : List.of("DIRECTOR", "TECNICO", "DOCENTE", "ESTUDIANTE")) {
                Rol rol = new Rol();
                rol.setId((long) roles.size() + 1);
                rol.setNombre(nombre);
                roles.add(rol);
            }
        }

        Rol rol(String nombre) {
            return buscarPorNombre(nombre).orElseThrow();
        }

        @Override
        public List<Rol> listar() {
            return roles;
        }

        @Override
        public Optional<Rol> buscarPorNombre(String nombre) {
            return roles.stream().filter(rol -> rol.getNombre().equalsIgnoreCase(nombre)).findFirst();
        }
    }

    /** Usuarios de prueba sin base de datos. */
    private static final class UsuariosEnMemoria extends UsuarioRepositorio {

        private final List<Usuario> usuarios = new ArrayList<>();
        private final RolesEnMemoria roles;
        private Set<Long> conAsignacionesActivas = Set.of();

        UsuariosEnMemoria(RolesEnMemoria roles) {
            super(() -> {
                throw new IllegalStateException("No debe usar la base de datos");
            });
            this.roles = roles;
        }

        void agregar(Rol rol, String nombre, String apellido, String correo, boolean activo) {
            Usuario usuario = new Usuario();
            usuario.setRol(rol);
            usuario.setNombre(nombre);
            usuario.setApellido(apellido);
            usuario.setCorreo(correo);
            usuario.setContrasenia("secreta");
            usuario.setActivo(activo);
            guardar(usuario);
        }

        void conAsignacionesActivas(Set<Long> ids) {
            this.conAsignacionesActivas = ids;
        }

        @Override
        public Optional<Usuario> buscarPorId(long id) {
            return usuarios.stream().filter(usuario -> usuario.getId() == id).findFirst();
        }

        @Override
        public Optional<Usuario> buscarPorCorreo(String correo) {
            return usuarios.stream().filter(usuario -> usuario.getCorreo().equalsIgnoreCase(correo)).findFirst();
        }

        @Override
        public List<Usuario> listar(String nombreRol, Boolean activo) {
            return usuarios.stream()
                    .filter(usuario -> nombreRol == null || usuario.getRol().getNombre().equalsIgnoreCase(nombreRol))
                    .filter(usuario -> activo == null || usuario.isActivo() == activo)
                    .toList();
        }

        @Override
        public Usuario guardar(Usuario usuario) {
            if (usuario.getId() == null) {
                usuario.setId((long) usuarios.size() + 1);
                usuarios.add(usuario);
            }
            return usuario;
        }

        @Override
        public long contarDirectoresActivos() {
            return usuarios.stream()
                    .filter(usuario -> usuario.isActivo() && "DIRECTOR".equals(usuario.getRol().getNombre()))
                    .count();
        }

        @Override
        public boolean tieneAsignacionesActivas(long usuarioId) {
            return conAsignacionesActivas.contains(usuarioId);
        }
    }
}
