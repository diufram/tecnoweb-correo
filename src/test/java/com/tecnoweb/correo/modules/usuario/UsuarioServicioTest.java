package com.tecnoweb.correo.modules.usuario;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.tecnoweb.correo.modules.categoria.CategoriaRepositorio;
import com.tecnoweb.correo.modules.categoria.CategoriaServicio;
import com.tecnoweb.correo.modules.faq.FaqRepositorio;
import com.tecnoweb.correo.modules.faq.FaqServicio;
import com.tecnoweb.correo.modules.rol.RolRepositorio;
import com.tecnoweb.correo.modules.rol.RolServicio;
import com.tecnoweb.correo.core.comandos.AnalizadorLexico;
import com.tecnoweb.correo.core.dto.RespuestaDTO;
import com.tecnoweb.correo.core.email.CorreoEntrante;
import com.tecnoweb.correo.core.database.models.Rol;
import com.tecnoweb.correo.core.database.models.Usuario;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class UsuarioServicioTest {
    private static final String DIRECTOR = "director@correo.com";
    private static final String TECNICO = "tecnico@correo.com";
    private static final Supplier<EntityManager> SIN_BASE_DE_DATOS = () -> {
        throw new IllegalStateException("No debe usar la base de datos");
    };

    private RolesEnMemoria roles;
    private UsuariosEnMemoria usuarios;
    private AnalizadorLexico analizador;

    @BeforeEach
    void preparar() {
        roles = new RolesEnMemoria();
        usuarios = new UsuariosEnMemoria(roles);
        usuarios.agregar(roles.rol("DIRECTOR"), "Admin", "Director", DIRECTOR, true);
        usuarios.agregar(roles.rol("TECNICO"), "Luis", "Paz", TECNICO, true);

        analizador = new AnalizadorLexico(new UsuarioServicio(usuarios), new RolServicio(roles),
                new FaqServicio(new FaqRepositorio(SIN_BASE_DE_DATOS)),
                new CategoriaServicio(new CategoriaRepositorio(SIN_BASE_DE_DATOS)), null, null, null, null, null, null);
    }

    private RespuestaDTO ejecutar(String remitente, String comando) {
        return analizador.analizar(
                new CorreoEntrante(remitente, "Remitente", comando, "<id@correo.com>", List.of(), "", List.of()));
    }

    @Test
    void visitanteSeRegistraComoSolicitanteConSuPropioCorreo() {
        RespuestaDTO respuesta = ejecutar("ana@correo.com",
                "REGISTRAR_SOLICITANTE[4, \"Ana\", \"Rojas\", \"clave123\"]");

        assertNull(respuesta.getError());
        assertEquals("Solicitante Registrado", respuesta.getTitulo());
        Usuario creado = usuarios.buscarPorCorreo("ana@correo.com").orElseThrow();
        assertEquals("ESTUDIANTE", creado.getRol().getNombre());
        assertTrue(creado.isActivo());
    }

    @Test
    void elRolDelSolicitanteSeIndicaPorId() {
        RespuestaDTO respuesta = ejecutar("luis@correo.com",
                "REGISTRAR_SOLICITANTE[3, \"Luis\", \"Gil\", \"clave123\"]");

        assertNull(respuesta.getError());
        assertEquals("DOCENTE", usuarios.buscarPorCorreo("luis@correo.com").orElseThrow().getRol().getNombre());
    }

    @Test
    void solicitanteNoPuedeRegistrarseConUnRolInterno() {
        RespuestaDTO respuesta = ejecutar("ana@correo.com",
                "REGISTRAR_SOLICITANTE[1, \"Ana\", \"Rojas\", \"clave123\"]");

        assertTrue(respuesta.getError().startsWith(
                "El rol 1 no es válido. Solo puedes registrarte como DOCENTE (3) o ESTUDIANTE (4)."));
    }

    @Test
    void solicitanteConCorreoYaRegistradoEsRechazado() {
        RespuestaDTO respuesta = ejecutar(TECNICO,
                "REGISTRAR_SOLICITANTE[3, \"Luis\", \"Paz\", \"clave123\"]");

        assertTrue(respuesta.getError().startsWith("El correo 'tecnico@correo.com' ya está registrado."));
    }

    @Test
    void soloElDirectorRegistraTecnicos() {
        String comando = "REGISTRAR_TECNICO[\"Eva\", \"Gil\", \"eva@correo.com\", \"clave123\"]";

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
                "REGISTRAR_TECNICO[\"Eva\", \"Gil\"]");

        assertTrue(respuesta.getError().startsWith("El campo 'correo' es obligatorio."));
    }

    @Test
    void tecnicoConCorreoYaRegistradoEsRechazado() {
        RespuestaDTO respuesta = ejecutar(DIRECTOR,
                "REGISTRAR_TECNICO[\"Luis\", \"Paz\", \"tecnico@correo.com\", \"clave123\"]");

        assertTrue(respuesta.getError().startsWith("El correo 'tecnico@correo.com' ya está registrado."));
    }

    @Test
    void soloElDirectorListaUsuarios() {
        RespuestaDTO comoTecnico = ejecutar(TECNICO, "LISTAR_USUARIO[*]");
        RespuestaDTO comoDirector = ejecutar(DIRECTOR, "LISTAR_USUARIO[*]");

        assertTrue(comoTecnico.getError().startsWith("No tienes permiso para ejecutar este comando."));
        assertNull(comoDirector.getError());
        assertEquals(3, comoDirector.getDatos().length);
        assertEquals("director@correo.com", comoDirector.getDatos()[1][3]);
    }

    @Test
    void mostrarUsuarioInexistenteDevuelveError() {
        RespuestaDTO respuesta = ejecutar(DIRECTOR, "MOSTRAR_USUARIO[99]");

        assertTrue(respuesta.getError().startsWith("No se encontró el usuario con id 99."));
    }

    @Test
    void actualizarSinCamposEsRechazado() {
        RespuestaDTO respuesta = ejecutar(DIRECTOR, "ACTUALIZAR_USUARIO[2]");

        assertTrue(respuesta.getError().startsWith("Indica al menos un campo para actualizar."));
    }

    @Test
    void actualizarCambiaSoloLosCamposIndicados() {
        RespuestaDTO respuesta = ejecutar(DIRECTOR, "ACTUALIZAR_USUARIO[2, , \"Paz Soto\"]");

        assertNull(respuesta.getError());
        Usuario tecnico = usuarios.buscarPorCorreo(TECNICO).orElseThrow();
        assertEquals("Paz Soto", tecnico.getApellido());
        assertEquals("Luis", tecnico.getNombre());
    }

    @Test
    void actualizarCorreoOcupadoEsRechazado() {
        RespuestaDTO respuesta = ejecutar(DIRECTOR, "ACTUALIZAR_USUARIO[2, , , \"director@correo.com\"]");

        assertTrue(respuesta.getError().startsWith("El correo 'director@correo.com' ya está registrado."));
    }

    @Test
    void desactivarMarcaActivoEnFalsoSinBorrarLaFila() {
        RespuestaDTO respuesta = ejecutar(DIRECTOR, "DESACTIVAR_USUARIO[2]");

        assertNull(respuesta.getError());
        assertFalse(usuarios.buscarPorCorreo(TECNICO).orElseThrow().isActivo());
    }

    @Test
    void sintaxisIncorrectaDevuelveUnError() {
        RespuestaDTO respuesta = ejecutar(DIRECTOR, "hola, necesito ayuda");

        assertTrue(respuesta.getError().startsWith("Se esperaba '['"));
    }

    @Test
    void comandoInexistenteDevuelveUnError() {
        RespuestaDTO respuesta = ejecutar(DIRECTOR, "INVENTAR[*]");

        assertEquals("El comando 'INVENTAR' no existe. Usa AYUDA[*] para ver los comandos disponibles.",
                respuesta.getError());
    }

    @Test
    void ayudaEsPublicaYListaTodosLosComandos() {
        RespuestaDTO respuesta = ejecutar("visitante@correo.com", "AYUDA[*]");

        assertNull(respuesta.getError());
        assertEquals("AYUDA", respuesta.getDatos()[1][0]);
        assertEquals(34, respuesta.getDatos().length);
    }

    @Test
    void rolDeLaTablaRolNoDependeDeSiElUsuarioEstaActivo() {
        usuarios.agregar(roles.rol("DIRECTOR"), "Viejo", "Director", "viejo@correo.com", false);

        assertNull(ejecutar("viejo@correo.com", "LISTAR_USUARIO[*]").getError());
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
            return roles.stream().filter(rol -> rol.getNombre().equals(nombre)).findFirst().orElseThrow();
        }

        @Override
        public List<Rol> listar() {
            return roles;
        }
    }

    private static final class UsuariosEnMemoria extends UsuarioRepositorio {
        private final List<Usuario> usuarios = new ArrayList<>();
        private final RolesEnMemoria roles;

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
            crear(usuario);
        }

        @Override
        public Optional<Usuario> buscarPorId(long id) {
            return usuarios.stream().filter(usuario -> usuario.getId() == id).findFirst();
        }

        @Override
        public boolean tieneRol(String correo, String... rolesPermitidos) {
            return buscarPorCorreo(correo)
                    .map(usuario -> List.of(rolesPermitidos).contains(usuario.getRol().getNombre()))
                    .orElse(false);
        }

        @Override
        public Optional<Usuario> buscarPorCorreo(String correo) {
            return usuarios.stream().filter(usuario -> usuario.getCorreo().equalsIgnoreCase(correo)).findFirst();
        }

        @Override
        public List<Usuario> listar() {
            return List.copyOf(usuarios);
        }

        @Override
        public Usuario crear(Usuario usuario) {
            usuario.setId((long) usuarios.size() + 1);
            usuarios.add(usuario);
            return usuario;
        }

        @Override
        public void actualizar(Usuario usuario) {
        }

        @Override
        public void desactivar(long id) {
        }

    }
}
