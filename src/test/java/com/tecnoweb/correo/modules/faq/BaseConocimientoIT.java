package com.tecnoweb.correo.modules.faq;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import com.tecnoweb.correo.core.comandos.AnalizadorLexico;
import com.tecnoweb.correo.core.database.ConexionBd;
import com.tecnoweb.correo.core.database.models.Categoria;
import com.tecnoweb.correo.core.database.models.Faq;
import com.tecnoweb.correo.core.database.models.Usuario;
import com.tecnoweb.correo.core.database.seeders.RolSeeder;
import com.tecnoweb.correo.core.dto.RespuestaDTO;
import com.tecnoweb.correo.core.email.CorreoEntrante;
import com.tecnoweb.correo.modules.categoria.CategoriaRepositorio;
import com.tecnoweb.correo.modules.categoria.CategoriaServicio;
import com.tecnoweb.correo.modules.rol.RolRepositorio;
import com.tecnoweb.correo.modules.rol.RolServicio;
import com.tecnoweb.correo.modules.rol.RolSistema;
import com.tecnoweb.correo.modules.usuario.UsuarioRepositorio;
import com.tecnoweb.correo.modules.usuario.UsuarioServicio;
import jakarta.persistence.EntityManager;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class BaseConocimientoIT {
    private static final String MARCA = "IT-";
    private static final String DOMINIO = "@integracion.test";

    private final UsuarioRepositorio usuarios = new UsuarioRepositorio();
    private final FaqRepositorio faqs = new FaqRepositorio();
    private final CategoriaRepositorio categorias = new CategoriaRepositorio();
    private final AnalizadorLexico analizador = new AnalizadorLexico(new UsuarioServicio(usuarios),
            new RolServicio(new RolRepositorio()), new FaqServicio(faqs), new CategoriaServicio(categorias), null, null, null, null, null, null);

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
        director = "it-" + UUID.randomUUID() + DOMINIO;
        Usuario usuario = new Usuario();
        usuario.setRol(RolSistema.DIRECTOR.comoRol());
        usuario.setNombre("Prueba");
        usuario.setApellido("Integracion");
        usuario.setCorreo(director);
        usuario.setContrasenia("x");
        usuario.setActivo(true);
        usuarios.crear(usuario);
    }

    @AfterEach
    void borrarDatosDePrueba() {
        EntityManager gestor = ConexionBd.getGestorEntidades();
        try {
            gestor.getTransaction().begin();
            gestor.createQuery("DELETE FROM Usuario u WHERE u.correo LIKE :patron")
                    .setParameter("patron", "%" + DOMINIO).executeUpdate();
            gestor.createQuery("DELETE FROM Faq f WHERE f.pregunta LIKE :patron")
                    .setParameter("patron", MARCA + "%").executeUpdate();
            gestor.createQuery("DELETE FROM Categoria c WHERE c.nombre LIKE :patron")
                    .setParameter("patron", MARCA + "%").executeUpdate();
            gestor.getTransaction().commit();
        } finally {
            gestor.close();
        }
    }

    @Test
    void soloElDirectorAdministraFaqYCategorias() {
        String visitante = "it-" + UUID.randomUUID() + DOMINIO;

        RespuestaDTO faq = ejecutar(visitante, "REGISTRAR_FAQ[\"" + MARCA + "p\", \"Respuesta\"]");
        RespuestaDTO categoria = ejecutar(visitante, "REGISTRAR_CATEGORIA[\"" + MARCA + "c\"]");

        assertTrue(faq.getError().startsWith("No tienes permiso para ejecutar este comando."));
        assertTrue(categoria.getError().startsWith("No tienes permiso para ejecutar este comando."));
    }

    @Test
    void faqSeRegistraSeListaSeMuestraSeActualizaYSeDesactiva() {
        String pregunta = MARCA + UUID.randomUUID();

        RespuestaDTO registrada = ejecutar(director, "REGISTRAR_FAQ[\"" + pregunta + "\", \"Respuesta\"]");
        Long id = idDeFaq(pregunta);
        RespuestaDTO mostrada = ejecutar(director, "MOSTRAR_FAQ[" + id + "]");
        RespuestaDTO actualizada = ejecutar(director, "ACTUALIZAR_FAQ[" + id + ", , \"Nueva respuesta\"]");
        Faq despuesDeActualizar = faqs.buscarPorId(id).orElseThrow();
        RespuestaDTO desactivada = ejecutar(director, "DESACTIVAR_FAQ[" + id + "]");

        assertNull(registrada.getError());
        assertEquals(pregunta, mostrada.getDatos()[1][1]);
        assertNull(actualizada.getError());
        assertEquals("Nueva respuesta", despuesDeActualizar.getRespuesta());
        assertEquals(pregunta, despuesDeActualizar.getPregunta());
        assertNull(desactivada.getError());
        assertFalse(faqs.buscarPorId(id).orElseThrow().isActivo());
        assertTrue(contiene(ejecutar(director, "LISTAR_FAQ[false]"), pregunta));
        assertFalse(contiene(ejecutar(director, "LISTAR_FAQ[true]"), pregunta));
        assertTrue(contiene(ejecutar(director, "LISTAR_FAQ[*]"), pregunta));
    }

    @Test
    void faqConLaMismaPreguntaSePermite() {
        String pregunta = MARCA + UUID.randomUUID();

        RespuestaDTO primera = ejecutar(director, "REGISTRAR_FAQ[\"" + pregunta + "\", \"Respuesta a\"]");
        RespuestaDTO repetida = ejecutar(director, "REGISTRAR_FAQ[\"" + pregunta + "\", \"Respuesta b\"]");

        assertNull(primera.getError());
        assertNull(repetida.getError());
    }

    @Test
    void faqInexistenteYActualizarSinCamposSonRechazados() {
        assertTrue(ejecutar(director, "MOSTRAR_FAQ[2000000000]").getError().startsWith("No se encontró la FAQ"));
        assertTrue(ejecutar(director, "ACTUALIZAR_FAQ[1]").getError()
                .startsWith("Indica al menos un campo para actualizar."));
    }

    @Test
    void categoriaSeRegistraSeActualizaYSeDesactivaYPermiteNombresRepetidos() {
        String nombre = MARCA + UUID.randomUUID();

        RespuestaDTO sinDescripcion = ejecutar(director, "REGISTRAR_CATEGORIA[\"" + nombre + "\"]");
        RespuestaDTO repetida = ejecutar(director, "REGISTRAR_CATEGORIA[\"" + nombre + "\", \"Con descripcion\"]");
        Long id = idDeCategoria(nombre);
        RespuestaDTO actualizada = ejecutar(director, "ACTUALIZAR_CATEGORIA[" + id + ", , \"Nueva\"]");
        Categoria despues = categorias.buscarPorId(id).orElseThrow();
        RespuestaDTO desactivada = ejecutar(director, "DESACTIVAR_CATEGORIA[" + id + "]");

        assertNull(sinDescripcion.getError());
        assertNull(repetida.getError());
        assertNull(actualizada.getError());
        assertEquals("Nueva", despues.getDescripcion());
        assertEquals(nombre, despues.getNombre());
        assertNull(desactivada.getError());
        assertFalse(categorias.buscarPorId(id).orElseThrow().isActivo());
        assertTrue(contiene(ejecutar(director, "LISTAR_CATEGORIA[*]"), nombre));
        assertTrue(ejecutar(director, "MOSTRAR_CATEGORIA[2000000000]").getError()
                .startsWith("No se encontró la categoría"));
    }

    private Long idDeFaq(String pregunta) {
        return faqs.listar().stream().filter(faq -> faq.getPregunta().equals(pregunta)).findFirst().orElseThrow()
                .getId();
    }

    private Long idDeCategoria(String nombre) {
        return categorias.listar().stream().filter(categoria -> categoria.getNombre().equals(nombre)).findFirst()
                .orElseThrow().getId();
    }

    private static boolean contiene(RespuestaDTO respuesta, String texto) {
        return Arrays.stream(respuesta.getDatos()).anyMatch(fila -> Arrays.asList(fila).contains(texto));
    }

    private RespuestaDTO ejecutar(String remitente, String comando) {
        return analizador.analizar(
                new CorreoEntrante(remitente, "Remitente", comando, "<id@correo.com>", List.of(), "", List.of()));
    }
}
