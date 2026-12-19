package com.tecnoweb.correo.core.seeders;

import static org.junit.jupiter.api.Assertions.assertEquals;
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
        when(roles.buscarPorCodigo("DIR")).thenReturn(Optional.of(new Rol()));
        when(roles.buscarPorCodigo("TEC")).thenReturn(Optional.of(new Rol()));
        when(roles.buscarPorCodigo("DOC")).thenReturn(Optional.empty());
        when(roles.buscarPorCodigo("EST")).thenReturn(Optional.empty());
        when(roles.buscarPorCodigo("VIS")).thenReturn(Optional.empty());

        new RolSeeder(roles, logger).sembrarSiNoExiste();

        ArgumentCaptor<Rol> creados = ArgumentCaptor.forClass(Rol.class);
        verify(roles, times(3)).crear(creados.capture());
        assertEquals(List.of("DOCENTE", "ESTUDIANTE", "VISITANTE"),
                creados.getAllValues().stream().map(Rol::getNombre).toList());
        assertEquals(List.of("DOC", "EST", "VIS"), creados.getAllValues().stream().map(Rol::getCodigo).toList());
        assertTrue(creados.getAllValues().stream().noneMatch(Rol::isEsInterno));
        assertTrue(creados.getAllValues().stream().allMatch(rol -> !rol.getDescripcion().isBlank()));
    }

    @Test
    void elSeederDeUsuariosGuardaLaContraseniaConHashYElRolCorrespondiente() {
        Rol rol = new Rol();
        rol.setNombre("DIRECTOR");
        rol.setEsInterno(true);
        when(usuarios.existePorCorreo(any())).thenReturn(false);
        when(roles.buscarPorCodigo(any())).thenReturn(Optional.of(rol));

        new UsuarioSeeder(usuarios, roles, hash, logger).sembrarSiNoExiste();

        ArgumentCaptor<Usuario> creados = ArgumentCaptor.forClass(Usuario.class);
        verify(usuarios, times(3)).crear(creados.capture());
        Usuario director = creados.getAllValues().get(0);
        assertTrue(director.getContrasenia().startsWith("$2"));
        assertTrue(creados.getAllValues().stream().map(Usuario::getContrasenia).distinct().count() == 3);
        assertTrue(director.isActivo());
        assertEquals("0000001", director.getCi());
        assertTrue(director.isSesion());
    }

    @Test
    void noVuelveACrearUsuariosQueYaExisten() {
        when(usuarios.existePorCorreo(any())).thenReturn(true);

        new UsuarioSeeder(usuarios, roles, hash, logger).sembrarSiNoExiste();

        verify(usuarios, never()).crear(any());
    }

    @Test
    void fallaConUnMensajeClaroSiLosRolesAunNoSeSembraron() {
        when(usuarios.existePorCorreo(any())).thenReturn(false);
        when(roles.buscarPorCodigo(any())).thenReturn(Optional.empty());

        IllegalStateException error = assertThrows(IllegalStateException.class,
                () -> new UsuarioSeeder(usuarios, roles, hash, logger).sembrarSiNoExiste());

        assertTrue(error.getMessage().contains("RolSeeder"));
    }

}
