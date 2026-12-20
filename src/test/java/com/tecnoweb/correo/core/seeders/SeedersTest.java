package com.tecnoweb.correo.core.seeders;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.tecnoweb.correo.core.logging.Logger;
import com.tecnoweb.correo.core.models.Faq;
import com.tecnoweb.correo.core.models.Rol;
import com.tecnoweb.correo.core.models.Usuario;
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

        new UsuarioSeeder(new HashContrasenia(), logger).sembrarSiNoExiste();

        List<Usuario> usuarios = Usuario.listar();
        assertEquals(3, usuarios.size());
        Usuario director = Usuario.buscarPorCi("0000001").orElseThrow();
        assertTrue(director.getContrasenia().startsWith("$2"));
        assertEquals(3, usuarios.stream().map(Usuario::getContrasenia).distinct().count());
        assertTrue(director.isActivo());
        assertTrue(director.isSesion());
        assertEquals("DIRECTOR", director.getRol().getNombre());
    }

    @Test
    void noVuelveACrearUsuariosQueYaExisten() {
        new RolSeeder(logger).sembrarSiNoExiste();
        new UsuarioSeeder(new HashContrasenia(), logger).sembrarSiNoExiste();

        new UsuarioSeeder(new HashContrasenia(), logger).sembrarSiNoExiste();

        assertEquals(3, Usuario.listar().size());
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
        assertEquals(5, faqs.size());
        assertTrue(faqs.stream().allMatch(Faq::isActivo));
        assertTrue(faqs.stream().allMatch(faq -> "0000001".equals(faq.getUsuarioCi())));
        assertTrue(faqs.stream().anyMatch(faq -> faq.getPregunta().equals("Olvidé mi contraseña")));
    }

    @Test
    void elSeederDeFaqNoDuplicaLasQueYaExisten() {
        sembrarRolesYUsuarios();
        new FaqSeeder(logger).sembrarSiNoExiste();

        new FaqSeeder(logger).sembrarSiNoExiste();

        assertEquals(5, Faq.listar().size());
    }

    @Test
    void elSeederDeFaqFallaConUnMensajeClaroSiNoHayDirector() {
        IllegalStateException error = assertThrows(IllegalStateException.class,
                () -> new FaqSeeder(logger).sembrarSiNoExiste());

        assertTrue(error.getMessage().contains("UsuarioSeeder"));
    }

    @Test
    void elSeederGeneralSiembraRolesUsuariosYFaq() {
        new DatabaseSeeder(new RolSeeder(logger), new UsuarioSeeder(new HashContrasenia(), logger),
                new FaqSeeder(logger), logger).sembrarSiNoExiste();

        assertEquals(5, Rol.listar().size());
        assertEquals(3, Usuario.listar().size());
        assertEquals(5, Faq.listar().size());
    }

    private void sembrarRolesYUsuarios() {
        new RolSeeder(logger).sembrarSiNoExiste();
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
