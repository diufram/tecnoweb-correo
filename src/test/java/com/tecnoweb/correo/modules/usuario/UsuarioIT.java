package com.tecnoweb.correo.modules.usuario;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import com.tecnoweb.correo.core.comandos.AnalizadorLexico;
import com.tecnoweb.correo.core.database.ConexionBd;
import com.tecnoweb.correo.core.database.models.Usuario;
import com.tecnoweb.correo.core.database.seeders.RolSeeder;
import com.tecnoweb.correo.core.dto.RespuestaDTO;
import com.tecnoweb.correo.core.email.CorreoEntrante;
import com.tecnoweb.correo.modules.categoria.CategoriaRepositorio;
import com.tecnoweb.correo.modules.categoria.CategoriaServicio;
import com.tecnoweb.correo.modules.faq.FaqRepositorio;
import com.tecnoweb.correo.modules.faq.FaqServicio;
import com.tecnoweb.correo.modules.rol.RolRepositorio;
import com.tecnoweb.correo.modules.rol.RolServicio;
import com.tecnoweb.correo.modules.rol.RolSistema;
import jakarta.persistence.EntityManager;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class UsuarioIT {
    private static final String DOMINIO = "@integracion.test";

    private final UsuarioRepositorio usuarios = new UsuarioRepositorio();
    private final AnalizadorLexico analizador = new AnalizadorLexico(new UsuarioServicio(usuarios),
            new RolServicio(new RolRepositorio()), new FaqServicio(new FaqRepositorio()),
            new CategoriaServicio(new CategoriaRepositorio()), null, null, null, null, null, null);

    private String director;

    @BeforeAll
    static void exigirBaseDeDatos() {
        boolean disponible;
        try {
            ConexionBd.getGestorEntidades().close();
            disponible = true;
        } catch (Throwable ex) {
            disponible = false;
        }
        assumeTrue(disponible, "No hay conexión a la base de datos del .env");
        RolSeeder.sembrarSiNoExiste();
    }

    @BeforeEach
    void crearDirector() {
        director = correoUnico();
        Usuario usuario = nuevoUsuario(director, RolSistema.DIRECTOR);
        usuarios.crear(usuario);
    }

    @AfterEach
    void borrarDatosDePrueba() {
        EntityManager gestor = ConexionBd.getGestorEntidades();
        try {
            gestor.getTransaction().begin();
            gestor.createQuery("DELETE FROM Usuario u WHERE u.correo LIKE :patron")
                    .setParameter("patron", "%" + DOMINIO)
                    .executeUpdate();
            gestor.getTransaction().commit();
        } finally {
            gestor.close();
        }
    }

    @Test
    void directorRegistraTecnicoYVisitanteNo() {
        String tecnico = correoUnico();
        String comando = "REGISTRAR_TECNICO[\"Eva\", \"Gil\", \"" + tecnico + "\", \"clave123\"]";

        RespuestaDTO comoVisitante = ejecutar(correoUnico(), comando);
        RespuestaDTO comoDirector = ejecutar(director, comando);

        assertTrue(comoVisitante.getError().startsWith("No tienes permiso para ejecutar este comando."));
        assertNull(comoDirector.getError());
        Usuario creado = usuarios.buscarPorCorreo(tecnico).orElseThrow();
        assertEquals("TECNICO", usuarios.buscarPorId(creado.getId()).orElseThrow().getRol().getNombre());
        assertTrue(creado.isActivo());
    }

    @Test
    void solicitanteSeRegistraUnaVezConSuPropioCorreo() {
        String solicitante = correoUnico();
        String comando = "REGISTRAR_SOLICITANTE[4, \"Ana\", \"Rojas\", \"clave123\"]";

        RespuestaDTO primera = ejecutar(solicitante, comando);
        RespuestaDTO repetida = ejecutar(solicitante, comando);

        assertNull(primera.getError());
        assertTrue(repetida.getError().startsWith("El correo '" + solicitante + "' ya está registrado."));
    }

    @Test
    void directorListaYMuestraUsuarios() {
        Long id = usuarios.buscarPorCorreo(director).orElseThrow().getId();

        RespuestaDTO listado = ejecutar(director, "LISTAR_USUARIO[*]");
        RespuestaDTO detalle = ejecutar(director, "MOSTRAR_USUARIO[" + id + "]");

        assertNull(listado.getError());
        assertTrue(Arrays.stream(listado.getDatos()).anyMatch(fila -> fila[3].equals(director)));
        assertEquals(director, detalle.getDatos()[1][3]);
        assertTrue(ejecutar(director, "MOSTRAR_USUARIO[2000000000]").getError().startsWith("No se encontró"));
    }

    @Test
    void actualizarCambiaSoloLosCamposIndicadosYLaFechaDeActualizacion() {
        Usuario antes = usuarios.buscarPorCorreo(director).orElseThrow();

        RespuestaDTO respuesta = ejecutar(director, "ACTUALIZAR_USUARIO[" + antes.getId() + ", , \"Nuevo\"]");

        assertNull(respuesta.getError());
        Usuario despues = usuarios.buscarPorId(antes.getId()).orElseThrow();
        assertEquals("Nuevo", despues.getApellido());
        assertEquals(antes.getNombre(), despues.getNombre());
        assertTrue(despues.getFechaActualizacion().isAfter(antes.getFechaActualizacion()));
    }

    @Test
    void actualizarCorreoLibreLoCambiaYCorreoOcupadoEsRechazado() {
        String ocupado = correoUnico();
        String libre = correoUnico();
        usuarios.crear(nuevoUsuario(ocupado, RolSistema.TECNICO));
        Long id = usuarios.buscarPorCorreo(director).orElseThrow().getId();

        RespuestaDTO rechazada = ejecutar(director, "ACTUALIZAR_USUARIO[" + id + ", , , \"" + ocupado + "\"]");
        RespuestaDTO aceptada = ejecutar(director, "ACTUALIZAR_USUARIO[" + id + ", , , \"" + libre + "\"]");

        assertTrue(rechazada.getError().startsWith("El correo '" + ocupado + "' ya está registrado."));
        assertNull(aceptada.getError());
        assertEquals(libre, usuarios.buscarPorId(id).orElseThrow().getCorreo());
    }

    @Test
    void desactivarMarcaActivoEnFalsoSinBorrarLaFila() {
        String tecnico = correoUnico();
        usuarios.crear(nuevoUsuario(tecnico, RolSistema.TECNICO));
        Long id = usuarios.buscarPorCorreo(tecnico).orElseThrow().getId();

        RespuestaDTO respuesta = ejecutar(director, "DESACTIVAR_USUARIO[" + id + "]");

        assertNull(respuesta.getError());
        assertFalse(usuarios.buscarPorId(id).orElseThrow().isActivo());
    }

    @Test
    void directorListaLosRolesSembrados() {
        RespuestaDTO respuesta = ejecutar(director, "LISTAR_ROL[*]");

        assertNull(respuesta.getError());
        List<String> nombres = Arrays.stream(respuesta.getDatos()).skip(1).map(fila -> fila[1]).toList();
        assertTrue(nombres.containsAll(List.of("DIRECTOR", "TECNICO", "DOCENTE", "ESTUDIANTE")));
    }

    private RespuestaDTO ejecutar(String remitente, String comando) {
        return analizador.analizar(
                new CorreoEntrante(remitente, "Remitente", comando, "<id@correo.com>", List.of(), "", List.of()));
    }

    private static String correoUnico() {
        return "it-" + UUID.randomUUID() + DOMINIO;
    }

    private static Usuario nuevoUsuario(String correo, RolSistema rol) {
        Usuario usuario = new Usuario();
        usuario.setRol(rol.comoRol());
        usuario.setNombre("Prueba");
        usuario.setApellido("Integracion");
        usuario.setCorreo(correo);
        usuario.setContrasenia("x");
        usuario.setActivo(true);
        return usuario;
    }
}
