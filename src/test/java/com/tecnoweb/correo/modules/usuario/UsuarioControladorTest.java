package com.tecnoweb.correo.modules.usuario;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.tecnoweb.correo.core.comandos.ErrorComando;
import com.tecnoweb.correo.core.comandos.ErrorPermiso;
import com.tecnoweb.correo.core.comandos.ProcesadorDeComandos;
import com.tecnoweb.correo.core.comandos.RegistradorDeComandos;
import com.tecnoweb.correo.core.comandos.Respuesta;
import com.tecnoweb.correo.core.logging.Logger;
import com.tecnoweb.correo.core.models.Rol;
import com.tecnoweb.correo.core.models.Usuario;
import com.tecnoweb.correo.core.seeders.RolSeeder;
import com.tecnoweb.correo.pruebas.BaseDeDatosDePrueba;
import com.tecnoweb.correo.core.validacion.ErrorValidacion;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

class UsuarioControladorTest {
    private static BaseDeDatosDePrueba baseDeDatos;

    @BeforeAll
    static void abrirLaBaseConDosUsuarios() {
        baseDeDatos = BaseDeDatosDePrueba.abrir();
        new RolSeeder(new Logger("TEST", List.of())).sembrarSiNoExiste();
        crearUsuario("1111111", "director@correo.com", "DIR");
        crearUsuario("2222222", "docente@correo.com", "DOC");
    }

    @AfterAll
    static void cerrarLaBase() {
        baseDeDatos.close();
    }

    private final UsuarioServicio servicio = mock(UsuarioServicio.class);
    private final RegistradorDeComandos registrador = new RegistradorDeComandos();
    private final ProcesadorDeComandos procesador = new ProcesadorDeComandos(registrador);

    UsuarioControladorTest() {
        registrador.registrar(new UsuarioComandos(new UsuarioControlador(servicio)));
    }

    @Test
    void registrarSolicitanteEsPublicoYUsaElCorreoDelRemitente() {
        when(servicio.registrarSolicitante(any(), any(), any(), any(), any(), any()))
                .thenReturn(usuario("1234567", "Ana", "ana@correo.com", "ESTUDIANTE"));

        Respuesta respuesta = ejecutar(
                "REGISTRAR_SOLICITANTE[rol_codigo=\"EST\", ci=\"1234567\", nombre=\"Ana\", apellido=\"Pérez\", contrasenia=\"clave123\"]", "ana@correo.com");

        verify(servicio).registrarSolicitante("EST", "1234567", "Ana", "Pérez", "clave123", "ana@correo.com");
        Respuesta.Detalle detalle = (Respuesta.Detalle) respuesta;
        assertEquals("Solicitante Registrado", detalle.titulo());
        assertEquals("ana@correo.com", detalle.campos().get("Correo"));
        assertEquals("1234567", detalle.campos().get("CI"));
        assertEquals("ESTUDIANTE", detalle.campos().get("Rol"));
    }

    @Test
    void agrupaLosErroresDeCadaCampoSinLlamarAlServicio() {
        ErrorValidacion error = assertThrows(ErrorValidacion.class, () -> ejecutar(
                "REGISTRAR_SOLICITANTE[rol_codigo=1, ci=\"12\", nombre=\"A1\", apellido=\"Pérez\", contrasenia=\"123\"]", "ana@correo.com"));

        assertEquals(Set.of("rol_codigo", "ci", "nombre", "contrasenia"), error.getErroresPorCampo().keySet());
        assertEquals("debe ser un texto entre comillas", error.getErroresPorCampo().get("rol_codigo"));
        assertEquals("debe contener solo letras", error.getErroresPorCampo().get("nombre"));
        verify(servicio, never()).registrarSolicitante(any(), any(), any(), any(), any(), any());
    }

    @Test
    void informaLosCamposObligatoriosAusentes() {
        ErrorValidacion error = assertThrows(ErrorValidacion.class,
                () -> ejecutar("REGISTRAR_SOLICITANTE[rol_codigo=\"EST\"]", "ana@correo.com"));

        assertEquals("es obligatorio", error.getErroresPorCampo().get("ci"));
        assertEquals("es obligatorio", error.getErroresPorCampo().get("nombre"));
        assertEquals("es obligatorio", error.getErroresPorCampo().get("apellido"));
        assertEquals("es obligatorio", error.getErroresPorCampo().get("contrasenia"));
    }

    @Test
    void rechazaParametrosQueElComandoNoDefine() {
        ErrorComando error = assertThrows(ErrorComando.class, () -> ejecutar(
                "REGISTRAR_SOLICITANTE[rol_codigo=\"EST\", ci=\"1234567\", nombre=\"Ana\", apellido=\"Pérez\", "
                        + "contrasenia=\"clave123\", sobra=\"x\"]", "ana@correo.com"));

        assertEquals("El parámetro 'sobra' no existe en el comando REGISTRAR_SOLICITANTE. Parámetros disponibles: "
                + "rol_codigo, ci, nombre, apellido, contrasenia.", error.getMessage());
    }

    @Test
    void registrarTecnicoSoloLoPuedeUsarElDirector() {
        assertThrows(ErrorPermiso.class, () -> ejecutar(
                "REGISTRAR_TECNICO[ci=\"7654321\", nombre=\"Luis\", apellido=\"Gómez\", correo=\"luis@correo.com\", contrasenia=\"clave123\"]",
                "docente@correo.com"));
        verify(servicio, never()).registrarTecnico(any(), any(), any(), any(), any());
    }

    @Test
    void registrarTecnicoValidaElFormatoDelCorreo() {
        ErrorValidacion error = assertThrows(ErrorValidacion.class, () -> ejecutar(
                "REGISTRAR_TECNICO[ci=\"7654321\", nombre=\"Luis\", apellido=\"Gómez\", correo=\"no-es-correo\", contrasenia=\"clave123\"]",
                "director@correo.com"));

        assertEquals("debe ser un correo válido", error.getErroresPorCampo().get("correo"));
    }

    @Test
    void actualizarEnviaNuloEnLosCamposOpcionalesAusentes() {
        when(servicio.actualizar(any(), any(), any(), any(), any(), any()))
                .thenReturn(usuario("1234567", "Anita", "ana@correo.com", "ESTUDIANTE"));

        ejecutar("ACTUALIZAR_USUARIO[ci=\"1234567\", nombre=\"Anita\", activo=false]", "director@correo.com");

        verify(servicio).actualizar("1234567", "Anita", null, null, null, false);
    }

    @Test
    void actualizarValidaLosCamposOpcionalesCuandoSeEnvian() {
        ErrorValidacion error = assertThrows(ErrorValidacion.class,
                () -> ejecutar("ACTUALIZAR_USUARIO[ci=\"1234567\", nombre=\"A\"]", "director@correo.com"));

        assertEquals("debe tener entre 2 y 100 caracteres", error.getErroresPorCampo().get("nombre"));
    }

    @Test
    void listarDevuelveUnaFilaPorUsuarioMasElEncabezado() {
        when(servicio.listar()).thenReturn(List.of(
                usuario("1111111", "Ana", "ana@correo.com", "DIRECTOR"),
                usuario("2222222", "Luis", "luis@correo.com", "TECNICO")));

        Respuesta.Tabla tabla = (Respuesta.Tabla) ejecutar("LISTAR_USUARIO[]", "director@correo.com");

        assertEquals(2, tabla.filas().size());
        assertEquals("Correo", tabla.encabezados().get(3));
        assertEquals("luis@correo.com", tabla.filas().get(1).get(3));
    }

    @Test
    void mostrarYDesactivarExigenUnCiValido() {
        ErrorValidacion error = assertThrows(ErrorValidacion.class,
                () -> ejecutar("MOSTRAR_USUARIO[ci=\"12\"]", "director@correo.com"));

        assertEquals("debe tener entre 5 y 20 caracteres", error.getErroresPorCampo().get("ci"));
        verify(servicio, never()).mostrar(any());
    }

    @Test
    void desactivarLlamaAlServicioConElCi() {
        when(servicio.desactivar("1234567")).thenReturn(usuario("1234567", "Ana", "ana@correo.com", "ESTUDIANTE"));

        Respuesta.Mensaje mensaje = (Respuesta.Mensaje) ejecutar("DESACTIVAR_USUARIO[ci=\"1234567\"]",
                "director@correo.com");

        assertEquals("Usuario Desactivado", mensaje.titulo());
        assertTrue(mensaje.subtitulo().contains("ana@correo.com"));
        verify(servicio).desactivar("1234567");
    }

    @Test
    void laAyudaListaLosSieteComandosDelModulo() {
        Respuesta.Tabla ayuda = (Respuesta.Tabla) ejecutar("HELP[]", "ana@correo.com");

        assertEquals(1 + 7, ayuda.filas().size());
        assertTrue(ayuda.filas().stream().anyMatch(fila -> fila.get(0).equals("REGISTRAR_SOLICITANTE")
                && fila.get(1).equals("Público")));
    }

    private Respuesta ejecutar(String asunto, String remitente) {
        return procesador.procesar(asunto, "", remitente);
    }

    private Usuario usuario(String ci, String nombre, String correo, String nombreRol) {
        Usuario usuario = new Usuario();
        usuario.setCi(ci);
        usuario.setNombre(nombre);
        usuario.setApellido("Pérez");
        usuario.setCorreo(correo);
        usuario.setActivo(true);
        usuario.setRol(rol(nombreRol));
        return usuario;
    }

    private static void crearUsuario(String ci, String correo, String codigoDeRol) {
        Usuario usuario = new Usuario();
        usuario.setCi(ci);
        usuario.setCorreo(correo);
        usuario.setNombre("Nombre");
        usuario.setRol(Rol.buscarPorCodigo(codigoDeRol).orElseThrow());
        usuario.crear();
    }

    private Rol rol(String nombre) {
        Rol rol = new Rol();
        rol.setNombre(nombre);
        return rol;
    }
}
