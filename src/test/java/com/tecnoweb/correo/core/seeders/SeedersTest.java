package com.tecnoweb.correo.core.seeders;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.tecnoweb.correo.core.logging.Logger;
import com.tecnoweb.correo.core.models.Rol;
import com.tecnoweb.correo.core.models.Usuario;
import com.tecnoweb.correo.core.repositorios.RolRepositorio;
import com.tecnoweb.correo.core.repositorios.UsuarioRepositorio;
import com.tecnoweb.correo.core.seguridad.HashContrasenia;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class SeedersTest {
    private final Logger logger = new Logger("SEED", List.of());
    private final RolRepositorio roles = mock(RolRepositorio.class);
    private final UsuarioRepositorio usuarios = mock(UsuarioRepositorio.class);
    private final HashContrasenia hash = new HashContrasenia();

    @Test
    void elSeederDeRolesInsertaSoloLosQueFaltan() {
        when(roles.buscarPorNombre("DIRECTOR")).thenReturn(Optional.of(new Rol()));
        when(roles.buscarPorNombre("TECNICO")).thenReturn(Optional.of(new Rol()));
        when(roles.buscarPorNombre("DOCENTE")).thenReturn(Optional.empty());
        when(roles.buscarPorNombre("ESTUDIANTE")).thenReturn(Optional.empty());
        when(roles.buscarPorNombre("VISITANTE")).thenReturn(Optional.empty());

        new RolSeeder(roles, logger).sembrarSiNoExiste();

        ArgumentCaptor<Rol> creados = ArgumentCaptor.forClass(Rol.class);
        verify(roles, times(3)).crear(creados.capture());
        assertEquals(List.of("DOCENTE", "ESTUDIANTE", "VISITANTE"),
                creados.getAllValues().stream().map(Rol::getNombre).toList());
    }

    @Test
    void elSeederDeUsuariosGuardaLaContraseniaConHashYElRolCorrespondiente() {
        Rol rol = new Rol();
        rol.setNombre("DIRECTOR");
        when(usuarios.existePorCorreo(any())).thenReturn(false);
        when(roles.buscarPorNombre(any())).thenReturn(Optional.of(rol));
        Map<String, String> entorno = Map.of("SEED_ADMIN_EMAIL", "jefe@correo.com", "SEED_CONTRASENIA", "clave-segura");

        new UsuarioSeeder(usuarios, roles, hash, entorno::get, logger).sembrarSiNoExiste();

        ArgumentCaptor<Usuario> creados = ArgumentCaptor.forClass(Usuario.class);
        verify(usuarios, times(3)).crear(creados.capture());
        Usuario director = creados.getAllValues().get(0);
        assertEquals("jefe@correo.com", director.getCorreo());
        assertNotEqualsPlano(director.getContrasenia(), "clave-segura");
        assertTrue(hash.coincide("clave-segura", director.getContrasenia()));
        assertTrue(director.isActivo());
    }

    @Test
    void noVuelveACrearUsuariosQueYaExisten() {
        when(usuarios.existePorCorreo(any())).thenReturn(true);

        new UsuarioSeeder(usuarios, roles, hash, clave -> null, logger).sembrarSiNoExiste();

        verify(usuarios, never()).crear(any());
    }

    @Test
    void fallaConUnMensajeClaroSiLosRolesAunNoSeSembraron() {
        when(usuarios.existePorCorreo(any())).thenReturn(false);
        when(roles.buscarPorNombre(any())).thenReturn(Optional.empty());

        IllegalStateException error = assertThrows(IllegalStateException.class,
                () -> new UsuarioSeeder(usuarios, roles, hash, clave -> null, logger).sembrarSiNoExiste());

        assertTrue(error.getMessage().contains("RolSeeder"));
    }

    private void assertNotEqualsPlano(String guardado, String plano) {
        assertFalse(guardado.equals(plano));
    }
}
