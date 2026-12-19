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
        when(roles.buscarPorId(4L)).thenReturn(Optional.of(rol(4L, "ESTUDIANTE")));
        when(usuarios.existePorCorreo("ana@correo.com")).thenReturn(false);

        Usuario creado = servicio.registrarSolicitante(4L, "Ana", "Pérez", "clave123", "ana@correo.com");

        assertEquals("ana@correo.com", creado.getCorreo());
        assertEquals("ESTUDIANTE", creado.getRol().getNombre());
        assertTrue(creado.isActivo());
        assertFalse(creado.getContrasenia().equals("clave123"));
        assertTrue(hash.coincide("clave123", creado.getContrasenia()));
    }

    @Test
    void rechazaUnRolQueNoEsDeAutorregistroListandoLosPermitidos() {
        when(roles.buscarPorId(1L)).thenReturn(Optional.of(rol(1L, "DIRECTOR")));
        when(roles.listar()).thenReturn(List.of(rol(1L, "DIRECTOR"), rol(3L, "DOCENTE"), rol(4L, "ESTUDIANTE")));

        ErrorAplicacion error = assertThrows(ErrorAplicacion.class,
                () -> servicio.registrarSolicitante(1L, "Ana", "Pérez", "clave123", "ana@correo.com"));

        assertEquals("El rol 1 no es válido. Puedes registrarte como: DOCENTE (3), ESTUDIANTE (4).", error.getMessage());
        verify(usuarios, never()).crear(any());
    }

    @Test
    void rechazaUnCorreoYaRegistrado() {
        when(roles.buscarPorId(4L)).thenReturn(Optional.of(rol(4L, "ESTUDIANTE")));
        when(usuarios.existePorCorreo("ana@correo.com")).thenReturn(true);

        ErrorAplicacion error = assertThrows(ErrorAplicacion.class,
                () -> servicio.registrarSolicitante(4L, "Ana", "Pérez", "clave123", "ana@correo.com"));

        assertEquals("El correo 'ana@correo.com' ya está registrado.", error.getMessage());
    }

    @Test
    void registraUnTecnicoConElRolTecnico() {
        when(roles.buscarPorNombre("TECNICO")).thenReturn(Optional.of(rol(2L, "TECNICO")));

        Usuario creado = servicio.registrarTecnico("Luis", "Gómez", "luis@correo.com", "clave123");

        assertEquals("TECNICO", creado.getRol().getNombre());
        assertEquals("luis@correo.com", creado.getCorreo());
    }

    @Test
    void siFaltaElRolTecnicoEnLaBdPideEjecutarSeed() {
        when(roles.buscarPorNombre("TECNICO")).thenReturn(Optional.empty());

        IllegalStateException error = assertThrows(IllegalStateException.class,
                () -> servicio.registrarTecnico("Luis", "Gómez", "luis@correo.com", "clave123"));

        assertTrue(error.getMessage().contains("seed"));
    }

    @Test
    void mostrarFallaConUnMensajeClaroSiElUsuarioNoExiste() {
        when(usuarios.buscarPorId(99L)).thenReturn(Optional.empty());

        ErrorAplicacion error = assertThrows(ErrorAplicacion.class, () -> servicio.mostrar(99L));

        assertEquals("No existe un usuario con id 99.", error.getMessage());
    }

    @Test
    void actualizarCambiaSoloLosCamposEnviados() {
        Usuario existente = usuario(7L, "Ana", "Pérez", "ana@correo.com");
        String hashOriginal = existente.getContrasenia();
        when(usuarios.buscarPorId(7L)).thenReturn(Optional.of(existente));

        Usuario resultado = servicio.actualizar(7L, "Anita", null, null, null, false);

        assertEquals("Anita", resultado.getNombre());
        assertEquals("Pérez", resultado.getApellido());
        assertEquals("ana@correo.com", resultado.getCorreo());
        assertEquals(hashOriginal, resultado.getContrasenia());
        assertFalse(resultado.isActivo());
    }

    @Test
    void actualizarGuardaLaNuevaContraseniaConHash() {
        Usuario existente = usuario(7L, "Ana", "Pérez", "ana@correo.com");
        when(usuarios.buscarPorId(7L)).thenReturn(Optional.of(existente));

        Usuario resultado = servicio.actualizar(7L, null, null, null, "nueva-clave", null);

        assertTrue(hash.coincide("nueva-clave", resultado.getContrasenia()));
    }

    @Test
    void actualizarRechazaUnCorreoQueYaPerteneceAOtroUsuario() {
        when(usuarios.buscarPorId(7L)).thenReturn(Optional.of(usuario(7L, "Ana", "Pérez", "ana@correo.com")));
        when(usuarios.existePorCorreo("luis@correo.com")).thenReturn(true);

        assertThrows(ErrorAplicacion.class, () -> servicio.actualizar(7L, null, null, "luis@correo.com", null, null));
        verify(usuarios, never()).actualizar(any());
    }

    @Test
    void actualizarPermiteRepetirElMismoCorreoConOtraCapitalizacion() {
        when(usuarios.buscarPorId(7L)).thenReturn(Optional.of(usuario(7L, "Ana", "Pérez", "ana@correo.com")));

        Usuario resultado = servicio.actualizar(7L, null, null, "ANA@correo.com", null, null);

        assertEquals("ana@correo.com", resultado.getCorreo());
        verify(usuarios, never()).existePorCorreo(any());
    }

    @Test
    void desactivarMarcaAlUsuarioComoInactivo() {
        when(usuarios.buscarPorId(7L)).thenReturn(Optional.of(usuario(7L, "Ana", "Pérez", "ana@correo.com")));

        assertFalse(servicio.desactivar(7L).isActivo());
    }

    private Rol rol(Long id, String nombre) {
        Rol rol = new Rol();
        rol.setId(id);
        rol.setNombre(nombre);
        return rol;
    }

    private Usuario usuario(Long id, String nombre, String apellido, String correo) {
        Usuario usuario = new Usuario();
        usuario.setId(id);
        usuario.setNombre(nombre);
        usuario.setApellido(apellido);
        usuario.setCorreo(correo);
        usuario.setContrasenia(hash.hashear("clave-original"));
        usuario.setActivo(true);
        usuario.setRol(rol(4L, "ESTUDIANTE"));
        return usuario;
    }
}
