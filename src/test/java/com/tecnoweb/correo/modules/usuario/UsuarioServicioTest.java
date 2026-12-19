package com.tecnoweb.correo.modules.usuario;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.tecnoweb.correo.core.database.Transacciones;
import com.tecnoweb.correo.core.errores.ErrorAplicacion;
import com.tecnoweb.correo.core.models.Rol;
import com.tecnoweb.correo.core.models.Usuario;
import com.tecnoweb.correo.core.repositorios.RolRepositorio;
import com.tecnoweb.correo.core.repositorios.UsuarioRepositorio;
import com.tecnoweb.correo.core.seguridad.HashContrasenia;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class UsuarioServicioTest {
    private final Transacciones transacciones = mock(Transacciones.class);
    private final UsuarioRepositorio usuarios = mock(UsuarioRepositorio.class);
    private final RolRepositorio roles = mock(RolRepositorio.class);
    private final HashContrasenia hash = new HashContrasenia();
    private final UsuarioServicio servicio = new UsuarioServicio(transacciones, usuarios, roles, hash);

    @BeforeEach
    @SuppressWarnings("unchecked")
    void ejecutarLasTransaccionesEnElMismoHilo() {
        when(transacciones.ejecutar(any(Supplier.class)))
                .thenAnswer(invocacion -> ((Supplier<Object>) invocacion.getArgument(0)).get());
        when(usuarios.crear(any())).thenAnswer(invocacion -> invocacion.getArgument(0));
        when(usuarios.actualizar(any())).thenAnswer(invocacion -> invocacion.getArgument(0));
    }

    @Test
    void registraUnSolicitanteConElCorreoDelRemitenteYLaContraseniaConHash() {
        when(roles.buscarPorCodigo("EST")).thenReturn(Optional.of(rol("EST", "ESTUDIANTE", false)));

        Usuario creado = servicio.registrarSolicitante("EST", "1234567", "Ana", "Pérez", "clave123", "ana@correo.com");

        assertEquals("ana@correo.com", creado.getCorreo());
        assertEquals("1234567", creado.getCi());
        assertEquals("ESTUDIANTE", creado.getRol().getNombre());
        assertTrue(creado.isActivo());
        assertFalse(creado.isSesion());
        assertFalse(creado.getContrasenia().equals("clave123"));
        assertTrue(hash.coincide("clave123", creado.getContrasenia()));
    }

    @Test
    void rechazaUnRolQueNoEsDeAutorregistroListandoLosPermitidos() {
        when(roles.buscarPorCodigo("DIR")).thenReturn(Optional.of(rol("DIR", "DIRECTOR", true)));
        when(roles.listar()).thenReturn(List.of(rol("DIR", "DIRECTOR", true), rol("DOC", "DOCENTE", false),
                rol("EST", "ESTUDIANTE", false)));

        ErrorAplicacion error = assertThrows(ErrorAplicacion.class,
                () -> servicio.registrarSolicitante("DIR", "1234567", "Ana", "Pérez", "clave123", "ana@correo.com"));

        assertEquals("El rol 'DIR' no es válido. Puedes registrarte como: DOCENTE (DOC), ESTUDIANTE (EST).",
                error.getMessage());
        verify(usuarios, never()).crear(any());
    }

    @Test
    void rechazaUnCorreoYaRegistrado() {
        when(roles.buscarPorCodigo("EST")).thenReturn(Optional.of(rol("EST", "ESTUDIANTE", false)));
        when(usuarios.existePorCorreo("ana@correo.com")).thenReturn(true);

        ErrorAplicacion error = assertThrows(ErrorAplicacion.class,
                () -> servicio.registrarSolicitante("EST", "1234567", "Ana", "Pérez", "clave123", "ana@correo.com"));

        assertEquals("El correo 'ana@correo.com' ya está registrado.", error.getMessage());
    }

    @Test
    void rechazaUnCiYaRegistrado() {
        when(roles.buscarPorCodigo("EST")).thenReturn(Optional.of(rol("EST", "ESTUDIANTE", false)));
        when(usuarios.existePorCi("1234567")).thenReturn(true);

        ErrorAplicacion error = assertThrows(ErrorAplicacion.class,
                () -> servicio.registrarSolicitante("EST", "1234567", "Ana", "Pérez", "clave123", "ana@correo.com"));

        assertEquals("El CI '1234567' ya está registrado.", error.getMessage());
        verify(usuarios, never()).crear(any());
    }

    @Test
    void registraUnTecnicoInternoConSesion() {
        when(roles.buscarPorNombre("TECNICO")).thenReturn(Optional.of(rol("TEC", "TECNICO", true)));

        Usuario creado = servicio.registrarTecnico("7654321", "Luis", "Gómez", "luis@correo.com", "clave123");

        assertEquals("TECNICO", creado.getRol().getNombre());
        assertEquals("luis@correo.com", creado.getCorreo());
        assertTrue(creado.isSesion());
    }

    @Test
    void siFaltaElRolTecnicoEnLaBdPideEjecutarSeed() {
        when(roles.buscarPorNombre("TECNICO")).thenReturn(Optional.empty());

        IllegalStateException error = assertThrows(IllegalStateException.class,
                () -> servicio.registrarTecnico("7654321", "Luis", "Gómez", "luis@correo.com", "clave123"));

        assertTrue(error.getMessage().contains("seed"));
    }

    @Test
    void mostrarFallaConUnMensajeClaroSiElUsuarioNoExiste() {
        when(usuarios.buscarPorCi("999")).thenReturn(Optional.empty());

        ErrorAplicacion error = assertThrows(ErrorAplicacion.class, () -> servicio.mostrar("999"));

        assertEquals("No existe un usuario con CI 999.", error.getMessage());
    }

    @Test
    void actualizarCambiaSoloLosCamposEnviados() {
        Usuario existente = usuario("1234567", "Ana", "Pérez", "ana@correo.com");
        String hashOriginal = existente.getContrasenia();
        when(usuarios.buscarPorCi("1234567")).thenReturn(Optional.of(existente));

        Usuario resultado = servicio.actualizar("1234567", "Anita", null, null, null, false);

        assertEquals("Anita", resultado.getNombre());
        assertEquals("Pérez", resultado.getApellido());
        assertEquals("ana@correo.com", resultado.getCorreo());
        assertEquals("1234567", resultado.getCi());
        assertEquals(hashOriginal, resultado.getContrasenia());
        assertFalse(resultado.isActivo());
    }

    @Test
    void actualizarGuardaLaNuevaContraseniaConHash() {
        Usuario existente = usuario("1234567", "Ana", "Pérez", "ana@correo.com");
        when(usuarios.buscarPorCi("1234567")).thenReturn(Optional.of(existente));

        Usuario resultado = servicio.actualizar("1234567", null, null, null, "nueva-clave", null);

        assertTrue(hash.coincide("nueva-clave", resultado.getContrasenia()));
    }

    @Test
    void actualizarRechazaUnCorreoQueYaPerteneceAOtroUsuario() {
        when(usuarios.buscarPorCi("1234567")).thenReturn(Optional.of(usuario("1234567", "Ana", "Pérez", "ana@correo.com")));
        when(usuarios.existePorCorreo("luis@correo.com")).thenReturn(true);

        assertThrows(ErrorAplicacion.class,
                () -> servicio.actualizar("1234567", null, null, "luis@correo.com", null, null));
        verify(usuarios, never()).actualizar(any());
    }

    @Test
    void actualizarPermiteRepetirElMismoCorreoConOtraCapitalizacion() {
        when(usuarios.buscarPorCi("1234567")).thenReturn(Optional.of(usuario("1234567", "Ana", "Pérez", "ana@correo.com")));

        Usuario resultado = servicio.actualizar("1234567", null, null, "ANA@correo.com", null, null);

        assertEquals("ana@correo.com", resultado.getCorreo());
        verify(usuarios, never()).existePorCorreo(any());
    }

    @Test
    void desactivarMarcaAlUsuarioComoInactivo() {
        when(usuarios.buscarPorCi("1234567")).thenReturn(Optional.of(usuario("1234567", "Ana", "Pérez", "ana@correo.com")));

        assertFalse(servicio.desactivar("1234567").isActivo());
    }

    private Rol rol(String codigo, String nombre, boolean interno) {
        Rol rol = new Rol();
        rol.setCodigo(codigo);
        rol.setNombre(nombre);
        rol.setEsInterno(interno);
        return rol;
    }

    private Usuario usuario(String ci, String nombre, String apellido, String correo) {
        Usuario usuario = new Usuario();
        usuario.setCi(ci);
        usuario.setNombre(nombre);
        usuario.setApellido(apellido);
        usuario.setCorreo(correo);
        usuario.setContrasenia(hash.hashear("clave-original"));
        usuario.setActivo(true);
        usuario.setRol(rol("EST", "ESTUDIANTE", false));
        return usuario;
    }
}
