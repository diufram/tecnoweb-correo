package com.tecnoweb.correo.core.seeders;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.tecnoweb.correo.core.logging.Logger;
import com.tecnoweb.correo.core.models.Categoria;
import com.tecnoweb.correo.core.models.Faq;
import com.tecnoweb.correo.core.models.Prioridad;
import com.tecnoweb.correo.core.models.Rol;
import com.tecnoweb.correo.core.models.Usuario;
import com.tecnoweb.correo.core.models.UsuarioCategoria;
import com.tecnoweb.correo.core.models.UsuarioPrioridad;
import com.tecnoweb.correo.core.seguridad.HashContrasenia;
import com.tecnoweb.correo.pruebas.BaseDeDatosDePrueba;
import java.util.List;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class SeedersTest {
    private static BaseDeDatosDePrueba baseDeDatos;

    private final Logger logger = new Logger("SEED", List.of());

    @BeforeAll
    static void abrirLaBase() {
        baseDeDatos = BaseDeDatosDePrueba.abrir();
    }

    @AfterAll
    static void cerrarLaBase() {
        baseDeDatos.close();
    }

    @BeforeEach
    void vaciarLaBase() {
        baseDeDatos.limpiar();
    }

    @Test
    void elSeederDeRolesInsertaSoloLosQueFaltan() {
        crearRol("DIR", "DIRECTOR");
        crearRol("TEC", "TECNICO");

        new RolSeeder(logger).sembrarSiNoExiste();

        List<Rol> roles = Rol.listar();
        assertEquals(List.of("DIR", "DOC", "EST", "TEC", "VIS"), roles.stream().map(Rol::getCodigo).toList());
        assertEquals(List.of("DIRECTOR", "DOCENTE", "ESTUDIANTE", "TECNICO", "VISITANTE"),
                roles.stream().map(Rol::getNombre).toList());
        assertTrue(roles.stream().allMatch(rol -> !rol.getDescripcion().isBlank()));
        assertTrue(Rol.buscarPorCodigo("DOC").orElseThrow().isEsInterno() == false);
    }

    @Test
    void sembrarDosVecesNoDuplicaLosRoles() {
        new RolSeeder(logger).sembrarSiNoExiste();
        new RolSeeder(logger).sembrarSiNoExiste();

        assertEquals(5, Rol.listar().size());
    }

    @Test
    void elSeederDeUsuariosGuardaLaContraseniaConHashYElRolCorrespondiente() {
        new RolSeeder(logger).sembrarSiNoExiste();
        new CategoriaSeeder(logger).sembrarSiNoExiste();
        new PrioridadSeeder(logger).sembrarSiNoExiste();

        new UsuarioSeeder(new HashContrasenia(), logger).sembrarSiNoExiste();

        List<Usuario> usuarios = Usuario.listar();
        assertEquals(5, usuarios.size());
        Usuario director = Usuario.buscarPorCi("0000001").orElseThrow();
        assertTrue(director.getContrasenia().startsWith("$2"));
        assertEquals(5, usuarios.stream().map(Usuario::getContrasenia).distinct().count());
        assertTrue(director.isActivo());
        assertTrue(director.isSesion());
        assertEquals("DIRECTOR", director.getRol().getNombre());
    }

    @Test
    void asociaTodasLasCategoriasYPrioridadesSoloADirectorYTecnicosSinDuplicar() {
        sembrarRolesYUsuarios();
        new UsuarioSeeder(new HashContrasenia(), logger).sembrarSiNoExiste();

        int totalCategorias = Categoria.listar().size();
        int totalPrioridades = Prioridad.listar().size();
        for (String ci : List.of("0000001", "4915112", "52152165")) {
            assertEquals(totalCategorias, UsuarioCategoria.listarPorUsuario(ci).size());
            assertEquals(totalPrioridades, UsuarioPrioridad.listarPorUsuario(ci).size());
        }
        for (String ci : List.of("0000002", "0000003")) {
            assertTrue(UsuarioCategoria.listarPorUsuario(ci).isEmpty());
            assertTrue(UsuarioPrioridad.listarPorUsuario(ci).isEmpty());
        }
    }

    @Test
    void noVuelveACrearUsuariosQueYaExisten() {
        sembrarRolesYUsuarios();

        new UsuarioSeeder(new HashContrasenia(), logger).sembrarSiNoExiste();

        assertEquals(5, Usuario.listar().size());
    }

    @Test
    void fallaConUnMensajeClaroSiLasCategoriasOPrioridadesAunNoSeSembraron() {
        new RolSeeder(logger).sembrarSiNoExiste();

        IllegalStateException sinCategorias = assertThrows(IllegalStateException.class,
                () -> new UsuarioSeeder(new HashContrasenia(), logger).sembrarSiNoExiste());
        assertTrue(sinCategorias.getMessage().contains("CategoriaSeeder"));

        new CategoriaSeeder(logger).sembrarSiNoExiste();
        IllegalStateException sinPrioridades = assertThrows(IllegalStateException.class,
                () -> new UsuarioSeeder(new HashContrasenia(), logger).sembrarSiNoExiste());
        assertTrue(sinPrioridades.getMessage().contains("PrioridadSeeder"));
    }

    @Test
    void fallaConUnMensajeClaroSiLosRolesAunNoSeSembraron() {
        IllegalStateException error = assertThrows(IllegalStateException.class,
                () -> new UsuarioSeeder(new HashContrasenia(), logger).sembrarSiNoExiste());

        assertTrue(error.getMessage().contains("RolSeeder"));
    }

    @Test
    void elSeederDeFaqInsertaLasPreguntasFrecuentesDelDirector() {
        sembrarRolesYUsuarios();

        new FaqSeeder(logger).sembrarSiNoExiste();

        List<Faq> faqs = Faq.listar();
        assertEquals(17, faqs.size());
        assertTrue(faqs.stream().allMatch(Faq::isActivo));
        assertTrue(faqs.stream().allMatch(faq -> "0000001".equals(faq.getUsuarioCi())));
        assertTrue(faqs.stream().anyMatch(faq -> faq.getPregunta().equals("Olvidé mi contraseña")));
    }

    @Test
    void elSeederDeFaqNoDuplicaLasQueYaExisten() {
        sembrarRolesYUsuarios();
        new FaqSeeder(logger).sembrarSiNoExiste();

        new FaqSeeder(logger).sembrarSiNoExiste();

        assertEquals(17, Faq.listar().size());
    }

    @Test
    void elSeederDeFaqFallaConUnMensajeClaroSiNoHayDirector() {
        IllegalStateException error = assertThrows(IllegalStateException.class,
                () -> new FaqSeeder(logger).sembrarSiNoExiste());

        assertTrue(error.getMessage().contains("UsuarioSeeder"));
    }

    @Test
    void elSeederDeCategoriasInsertaLosProblemasDeMoodleSinDuplicar() {
        new CategoriaSeeder(logger).sembrarSiNoExiste();
        new CategoriaSeeder(logger).sembrarSiNoExiste();

        List<Categoria> categorias = Categoria.listar();
        assertEquals(12, categorias.size());
        assertEquals(CategoriaSeeder.NOMBRES, categorias.stream().map(Categoria::getNombre).toList());
        assertTrue(categorias.stream().allMatch(categoria -> categoria.isActivo()
                && !categoria.getDescripcion().isBlank()));
    }

    @Test
    void elSeederDeCategoriasNoDuplicaUnaQueYaExisteConOtrasMayusculas() {
        Categoria existente = new Categoria();
        existente.setNombre("ENVÍO DE TAREAS");
        existente.crear();

        new CategoriaSeeder(logger).sembrarSiNoExiste();

        assertEquals(12, Categoria.listar().size());
    }

    @Test
    void elSeederDePrioridadesInsertaUrgenteAltaMediaYBajaConSuPesoYSla() {
        new PrioridadSeeder(logger).sembrarSiNoExiste();
        new PrioridadSeeder(logger).sembrarSiNoExiste();

        List<Prioridad> prioridades = Prioridad.listar().stream()
                .sorted(java.util.Comparator.comparing(Prioridad::getPesoNivel)).toList();
        assertEquals(List.of("URGENTE", "ALTA", "MEDIA", "BAJA"),
                prioridades.stream().map(Prioridad::getCodigo).toList());
        assertEquals(List.of(1, 2, 3, 4), prioridades.stream().map(Prioridad::getPesoNivel).toList());
        assertEquals(List.of(4, 8, 24, 72), prioridades.stream().map(Prioridad::getSlaHorasResolucion).toList());
        assertTrue(prioridades.stream().allMatch(Prioridad::isActivo));
    }

    @Test
    void elSeederGeneralSiembraTodasLasEntidades() {
        new DatabaseSeeder(new RolSeeder(logger), new UsuarioSeeder(new HashContrasenia(), logger),
                new CategoriaSeeder(logger), new PrioridadSeeder(logger), new FaqSeeder(logger), logger)
                .sembrarSiNoExiste();

        assertEquals(5, Rol.listar().size());
        assertEquals(5, Usuario.listar().size());
        assertEquals(12, Categoria.listar().size());
        assertEquals(4, Prioridad.listar().size());
        assertEquals(17, Faq.listar().size());
        assertEquals(12, UsuarioCategoria.listarPorUsuario("0000001").size());
        assertEquals(4, UsuarioPrioridad.listarPorUsuario("0000001").size());
        assertEquals(12, UsuarioCategoria.listarPorUsuario("4915112").size());
        assertEquals(4, UsuarioPrioridad.listarPorUsuario("4915112").size());
        assertTrue(UsuarioCategoria.listarPorUsuario("0000002").isEmpty());
        assertTrue(UsuarioPrioridad.listarPorUsuario("0000002").isEmpty());
    }

    private void sembrarRolesYUsuarios() {
        new RolSeeder(logger).sembrarSiNoExiste();
        new CategoriaSeeder(logger).sembrarSiNoExiste();
        new PrioridadSeeder(logger).sembrarSiNoExiste();
        new UsuarioSeeder(new HashContrasenia(), logger).sembrarSiNoExiste();
    }

    private void crearRol(String codigo, String nombre) {
        Rol rol = new Rol();
        rol.setCodigo(codigo);
        rol.setNombre(nombre);
        rol.setDescripcion("descripción");
        rol.crear();
    }
}
