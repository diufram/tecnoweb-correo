package com.tecnoweb.correo.modules.usuario;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.tecnoweb.correo.core.comandos.ErrorComando;
import com.tecnoweb.correo.core.comandos.ErrorPermiso;
import com.tecnoweb.correo.core.comandos.ProcesadorDeComandos;
import com.tecnoweb.correo.core.comandos.RegistradorDeComandos;
import com.tecnoweb.correo.core.comandos.Respuesta;
import com.tecnoweb.correo.core.models.Rol;
import com.tecnoweb.correo.core.models.Usuario;
import com.tecnoweb.correo.core.repositorios.UsuarioRepositorio;
import com.tecnoweb.correo.core.validacion.ErrorValidacion;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class UsuarioControladorTest {
    private final UsuarioServicio servicio = mock(UsuarioServicio.class);
    private final UsuarioRepositorio repositorio = mock(UsuarioRepositorio.class);
    private final RegistradorDeComandos registrador = new RegistradorDeComandos();
    private final ProcesadorDeComandos procesador = new ProcesadorDeComandos(registrador, repositorio);

    UsuarioControladorTest() {
        registrador.registrar(new UsuarioComandos(new UsuarioControlador(servicio)));
        when(repositorio.buscarPorCorreo("director@correo.com")).thenReturn(Optional.of(conRol("DIRECTOR")));
        when(repositorio.buscarPorCorreo("docente@correo.com")).thenReturn(Optional.of(conRol("DOCENTE")));
    }

    @Test
    void registrarSolicitanteEsPublicoYUsaElCorreoDelRemitente() {
        when(servicio.registrarSolicitante(any(), any(), any(), any(), any()))
                .thenReturn(usuario(9L, "Ana", "ana@correo.com", "ESTUDIANTE"));

        Respuesta respuesta = procesador.procesar(
                "REGISTRAR_SOLICITANTE[4,\"Ana\",\"Pérez\",\"clave123\"]", "ana@correo.com");

        verify(servicio).registrarSolicitante(4L, "Ana", "Pérez", "clave123", "ana@correo.com");
        Respuesta.Detalle detalle = (Respuesta.Detalle) respuesta;
        assertEquals("Solicitante Registrado", detalle.titulo());
        assertEquals("ana@correo.com", detalle.campos().get("Correo"));
        assertEquals("ESTUDIANTE", detalle.campos().get("Rol"));
    }

    @Test
    void agrupaLosErroresDeCadaCampoSinLlamarAlServicio() {
        ErrorValidacion error = assertThrows(ErrorValidacion.class, () -> procesador.procesar(
                "REGISTRAR_SOLICITANTE[0,\"A1\",\"Pérez\",\"123\"]", "ana@correo.com"));

        assertEquals(java.util.Set.of("rol_id", "nombre", "contrasenia"), error.getErroresPorCampo().keySet());
        assertEquals("debe ser mayor o igual que 1", error.getErroresPorCampo().get("rol_id"));
        assertEquals("debe contener solo letras", error.getErroresPorCampo().get("nombre"));
        verify(servicio, never()).registrarSolicitante(any(), any(), any(), any(), any());
    }

    @Test
    void informaLosCamposObligatoriosAusentes() {
        ErrorValidacion error = assertThrows(ErrorValidacion.class,
                () -> procesador.procesar("REGISTRAR_SOLICITANTE[4]", "ana@correo.com"));

        assertEquals("es obligatorio", error.getErroresPorCampo().get("nombre"));
        assertEquals("es obligatorio", error.getErroresPorCampo().get("apellido"));
        assertEquals("es obligatorio", error.getErroresPorCampo().get("contrasenia"));
    }

    @Test
    void rechazaMasValoresDeLosEsperados() {
        ErrorComando error = assertThrows(ErrorComando.class, () -> procesador.procesar(
                "REGISTRAR_SOLICITANTE[4,\"Ana\",\"Pérez\",\"clave123\",\"sobra\"]", "ana@correo.com"));

        assertEquals("Se esperaban como máximo 4 valores y llegaron 5.", error.getMessage());
    }

    @Test
    void registrarTecnicoSoloLoPuedeUsarElDirector() {
        assertThrows(ErrorPermiso.class, () -> procesador.procesar(
                "REGISTRAR_TECNICO[\"Luis\",\"Gómez\",\"luis@correo.com\",\"clave123\"]", "docente@correo.com"));
        verify(servicio, never()).registrarTecnico(any(), any(), any(), any());
    }

    @Test
    void registrarTecnicoValidaElFormatoDelCorreo() {
        ErrorValidacion error = assertThrows(ErrorValidacion.class, () -> procesador.procesar(
                "REGISTRAR_TECNICO[\"Luis\",\"Gómez\",\"no-es-correo\",\"clave123\"]", "director@correo.com"));

        assertEquals("debe ser un correo válido", error.getErroresPorCampo().get("correo"));
    }

    @Test
    void actualizarEnviaNuloEnLosCamposOpcionalesAusentes() {
        when(servicio.actualizar(any(), any(), any(), any(), any(), any()))
                .thenReturn(usuario(7L, "Anita", "ana@correo.com", "ESTUDIANTE"));

        procesador.procesar("ACTUALIZAR_USUARIO[7,\"Anita\",,,,false]", "director@correo.com");

        verify(servicio).actualizar(7L, "Anita", null, null, null, false);
    }

    @Test
    void actualizarValidaLosCamposOpcionalesCuandoSeEnvian() {
        ErrorValidacion error = assertThrows(ErrorValidacion.class,
                () -> procesador.procesar("ACTUALIZAR_USUARIO[7,\"A\"]", "director@correo.com"));

        assertEquals("debe tener entre 2 y 50 caracteres", error.getErroresPorCampo().get("nombre"));
    }

    @Test
    void listarDevuelveUnaFilaPorUsuarioMasElEncabezado() {
        when(servicio.listar()).thenReturn(List.of(
                usuario(1L, "Ana", "ana@correo.com", "DIRECTOR"), usuario(2L, "Luis", "luis@correo.com", "TECNICO")));

        Respuesta respuesta = procesador.procesar("LISTAR_USUARIO[*]", "director@correo.com");

        Respuesta.Tabla tabla = (Respuesta.Tabla) respuesta;
        assertEquals(2, tabla.filas().size());
        assertEquals("Correo", tabla.encabezados().get(3));
        assertEquals("luis@correo.com", tabla.filas().get(1).get(3));
    }

    @Test
    void mostrarYDesactivarExigenUnIdentificadorValido() {
        ErrorValidacion error = assertThrows(ErrorValidacion.class,
                () -> procesador.procesar("MOSTRAR_USUARIO[0]", "director@correo.com"));

        assertEquals("debe ser mayor o igual que 1", error.getErroresPorCampo().get("usuario_id"));
        verify(servicio, never()).mostrar(any());
    }

    @Test
    void desactivarLlamaAlServicioConElId() {
        when(servicio.desactivar(5L)).thenReturn(usuario(5L, "Ana", "ana@correo.com", "ESTUDIANTE"));

        Respuesta respuesta = procesador.procesar("DESACTIVAR_USUARIO[5]", "director@correo.com");

        Respuesta.Mensaje mensaje = (Respuesta.Mensaje) respuesta;
        assertEquals("Usuario Desactivado", mensaje.titulo());
        assertTrue(mensaje.subtitulo().contains("ana@correo.com"));
        verify(servicio).desactivar(eq(5L));
    }

    @Test
    void laAyudaListaLosSieteComandosDelModulo() {
        Respuesta.Tabla ayuda = (Respuesta.Tabla) procesador.procesar("AYUDA[*]", "ana@correo.com");

        assertEquals(1 + 7, ayuda.filas().size());
        assertTrue(ayuda.filas().stream().anyMatch(fila -> fila.get(0).equals("REGISTRAR_SOLICITANTE")
                && fila.get(1).equals("Público")));
    }

    private Usuario usuario(Long id, String nombre, String correo, String nombreRol) {
        Usuario usuario = new Usuario();
        usuario.setId(id);
        usuario.setNombre(nombre);
        usuario.setApellido("Pérez");
        usuario.setCorreo(correo);
        usuario.setActivo(true);
        usuario.setRol(rol(nombreRol));
        return usuario;
    }

    private Usuario conRol(String nombreRol) {
        Usuario usuario = new Usuario();
        usuario.setRol(rol(nombreRol));
        return usuario;
    }

    private Rol rol(String nombre) {
        Rol rol = new Rol();
        rol.setNombre(nombre);
        return rol;
    }
}
