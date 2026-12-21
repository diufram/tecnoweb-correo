package com.tecnoweb.correo.modules.usuario;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.tecnoweb.correo.core.errores.ErrorAplicacion;
import com.tecnoweb.correo.core.logging.Logger;
import com.tecnoweb.correo.core.models.Rol;
import com.tecnoweb.correo.core.models.Usuario;
import com.tecnoweb.correo.core.seeders.RolSeeder;
import com.tecnoweb.correo.core.seguridad.HashContrasenia;
import com.tecnoweb.correo.pruebas.BaseDeDatosDePrueba;
import java.util.List;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class UsuarioServicioTest {
    private static BaseDeDatosDePrueba baseDeDatos;

    private final HashContrasenia hash = new HashContrasenia();
    private final UsuarioServicio servicio = new UsuarioServicio(hash);

    @BeforeAll
    static void abrirLaBase() {
        baseDeDatos = BaseDeDatosDePrueba.abrir();
    }

    @AfterAll
    static void cerrarLaBase() {
        baseDeDatos.close();
    }

    @BeforeEach
    void dejarSoloLosRoles() {
        baseDeDatos.limpiar();
        new RolSeeder(new Logger("TEST", List.of())).sembrarSiNoExiste();
    }

    @Test
    void registraUnSolicitanteConElCorreoDelRemitenteYLaContraseniaConHash() {
        Usuario creado = servicio.registrarSolicitante("EST", "1234567", "Ana", "Pérez", "clave123", "ana@correo.com");

        assertEquals("ana@correo.com", creado.getCorreo());
        assertEquals("1234567", creado.getCi());
        assertEquals("ESTUDIANTE", creado.getRol().getNombre());
        assertTrue(creado.isActivo());
        assertFalse(creado.isSesion());
        assertFalse(creado.getContrasenia().equals("clave123"));
        assertTrue(hash.coincide("clave123", creado.getContrasenia()));
        assertTrue(Usuario.buscarPorCi("1234567").isPresent());
    }

    @Test
    void aceptaElCodigoDeRolSinImportarMayusculas() {
        Usuario creado = servicio.registrarSolicitante("est", "1234567", "Ana", "Pérez", "clave123", "ana@correo.com");

        assertEquals("EST", creado.getRolCodigo());
    }

    @Test
    void rechazaUnRolQueNoEsDeAutorregistroListandoLosPermitidos() {
        ErrorAplicacion error = assertThrows(ErrorAplicacion.class,
                () -> servicio.registrarSolicitante("DIR", "1234567", "Ana", "Pérez", "clave123", "ana@correo.com"));

        assertEquals("El rol 'DIR' no es válido. Puedes registrarte como: DOCENTE (DOC), ESTUDIANTE (EST), "
                + "VISITANTE (VIS).", error.getMessage());
        assertTrue(Usuario.listar().isEmpty());
    }

    @Test
    void rechazaUnCorreoYaRegistrado() {
        registrarEstudiante("1111111", "ana@correo.com");

        ErrorAplicacion error = assertThrows(ErrorAplicacion.class,
                () -> servicio.registrarSolicitante("EST", "2222222", "Ana", "Pérez", "clave123", "ana@correo.com"));

        assertEquals("El correo 'ana@correo.com' ya está registrado.", error.getMessage());
    }

    @Test
    void rechazaUnCiYaRegistrado() {
        registrarEstudiante("1234567", "ana@correo.com");

        ErrorAplicacion error = assertThrows(ErrorAplicacion.class,
                () -> servicio.registrarSolicitante("EST", "1234567", "Ana", "Pérez", "clave123", "otra@correo.com"));

        assertEquals("El CI '1234567' ya está registrado.", error.getMessage());
        assertEquals(1, Usuario.listar().size());
    }

    @Test
    void registraUnTecnicoInternoConSesion() {
        Usuario creado = servicio.registrarTecnico("7654321", "Luis", "Gómez", "luis@correo.com", "clave123");

        assertEquals("TECNICO", creado.getRol().getNombre());
        assertEquals("luis@correo.com", creado.getCorreo());
        assertTrue(creado.isSesion());
    }

    @Test
    void siFaltaElRolTecnicoEnLaBdPideEjecutarSeed() {
        Rol.buscarPorCodigo("TEC").orElseThrow().eliminar();

        IllegalStateException error = assertThrows(IllegalStateException.class,
                () -> servicio.registrarTecnico("7654321", "Luis", "Gómez", "luis@correo.com", "clave123"));

        assertTrue(error.getMessage().contains("seed"));
    }

    @Test
    void mostrarFallaConUnMensajeClaroSiElUsuarioNoExiste() {
        ErrorAplicacion error = assertThrows(ErrorAplicacion.class, () -> servicio.mostrar("999"));

        assertEquals("No existe un usuario con CI 999.", error.getMessage());
    }

    @Test
    void actualizarCambiaSoloLosCamposEnviados() {
        Usuario existente = registrarEstudiante("1234567", "ana@correo.com");

        Usuario resultado = servicio.actualizar("1234567", "Anita", null, null, null, false);

        assertEquals("Anita", resultado.getNombre());
        assertEquals("Pérez", resultado.getApellido());
        assertEquals("ana@correo.com", resultado.getCorreo());
        assertEquals("1234567", resultado.getCi());
        assertEquals(existente.getContrasenia(), resultado.getContrasenia());
        assertFalse(resultado.isActivo());
        assertFalse(Usuario.buscarPorCi("1234567").orElseThrow().isActivo());
    }

    @Test
    void actualizarGuardaLaNuevaContraseniaConHash() {
        registrarEstudiante("1234567", "ana@correo.com");

        Usuario resultado = servicio.actualizar("1234567", null, null, null, "nueva-clave", null);

        assertTrue(hash.coincide("nueva-clave", resultado.getContrasenia()));
    }

    @Test
    void actualizarRechazaUnCorreoQueYaPerteneceAOtroUsuario() {
        registrarEstudiante("1234567", "ana@correo.com");
        registrarEstudiante("7654321", "luis@correo.com");

        assertThrows(ErrorAplicacion.class,
                () -> servicio.actualizar("1234567", null, null, "luis@correo.com", null, null));
        assertEquals("ana@correo.com", Usuario.buscarPorCi("1234567").orElseThrow().getCorreo());
    }

    @Test
    void actualizarPermiteRepetirElMismoCorreoConOtraCapitalizacion() {
        registrarEstudiante("1234567", "ana@correo.com");

        Usuario resultado = servicio.actualizar("1234567", null, null, "ANA@correo.com", null, null);

        assertEquals("ana@correo.com", resultado.getCorreo());
    }

    @Test
    void desactivarMarcaAlUsuarioComoInactivo() {
        registrarEstudiante("1234567", "ana@correo.com");

        assertFalse(servicio.desactivar("1234567").isActivo());
    }

    @Test
    void listaLosRolesDelSistema() {
        assertEquals(List.of("DIR", "DOC", "EST", "TEC", "VIS"),
                servicio.listarRoles().stream().map(Rol::getCodigo).toList());
    }

    private Usuario registrarEstudiante(String ci, String correo) {
        return servicio.registrarSolicitante("EST", ci, "Ana", "Pérez", "clave123", correo);
    }
}
