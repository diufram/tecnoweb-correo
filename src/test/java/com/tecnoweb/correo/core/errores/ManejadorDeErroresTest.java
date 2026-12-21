package com.tecnoweb.correo.core.errores;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.tecnoweb.correo.core.database.ErrorBaseDatos;
import com.tecnoweb.correo.core.database.ManejadorErrorBd;
import com.tecnoweb.correo.core.logging.DestinoConsola;
import com.tecnoweb.correo.core.logging.Logger;
import com.tecnoweb.correo.core.validacion.ErrorValidacion;
import java.io.ByteArrayOutputStream;
import java.io.PrintStream;
import java.nio.charset.StandardCharsets;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.junit.jupiter.api.Test;

class ManejadorDeErroresTest {
    private final ByteArrayOutputStream consola = new ByteArrayOutputStream();
    private final Logger logger = new Logger("PRUEBA", List.of(
            new DestinoConsola(new PrintStream(consola, true, StandardCharsets.UTF_8), false)));
    private final ManejadorDeErrores manejador = new ManejadorDeErrores(List.of(
            new ManejadorErrorBd(),
            new ManejadorErrorAplicacion(),
            new ManejadorErrorInesperado()), logger);

    @Test
    void unErrorGenericoDeNegocioDevuelveSuMensaje() {
        ResultadoManejo resultado = manejador.manejar(new ErrorAplicacion("El correo ya está registrado."));

        assertEquals(Optional.of("El correo ya está registrado."), resultado.mensajeParaUsuario());
        assertFalse(resultado.reintentar());
        assertTrue(salida().contains("[WARNING] PRUEBA - El correo ya está registrado."));
    }

    @Test
    void unErrorDeValidacionDevuelveUnaLineaPorCampo() {
        Map<String, String> errores = new LinkedHashMap<>();
        errores.put("nombre", "es obligatorio");
        errores.put("rol_id", "debe ser un número entero");

        ResultadoManejo resultado = manejador.manejar(new ErrorValidacion(errores));

        assertEquals(Optional.of("El campo 'nombre' es obligatorio. El campo 'rol_id' debe ser un número entero."),
                resultado.mensajeParaUsuario());
    }

    @Test
    void unFalloRecuperableDeLaBdSeReintentaSinResponderAlUsuario() {
        ResultadoManejo resultado = manejador.manejar(new ErrorBaseDatos(new RuntimeException("sin red"), ErrorBaseDatos.Tipo.CONEXION));

        assertTrue(resultado.mensajeParaUsuario().isEmpty());
        assertTrue(resultado.reintentar());
        assertTrue(salida().contains("CONEXION"));
        assertTrue(salida().contains("sin red"));
        assertTrue(salida().contains("ManejadorDeErroresTest.java:"));
        assertTrue(salida().contains("Verifica que la base de datos esté activa y accesible"));
    }

    @Test
    void otroFalloDeLaBdResponde​ConUnMensajeGenericoYRegistraLaTraza() {
        ResultadoManejo resultado = manejador.manejar(new ErrorBaseDatos(new RuntimeException("clave duplicada"), ErrorBaseDatos.Tipo.DATO_DUPLICADO));

        assertEquals(Optional.of("Ya existe un registro con esos datos."), resultado.mensajeParaUsuario());
        assertFalse(resultado.reintentar());
        assertTrue(salida().contains("java.lang.RuntimeException: clave duplicada"));
    }

    @Test
    void cualquierOtroErrorDevuelveUnMensajeGenericoYRegistraLaTraza() {
        ResultadoManejo resultado = manejador.manejar(new IllegalStateException("boom"));

        assertEquals(Optional.of("Ocurrió un error, inténtalo nuevamente."), resultado.mensajeParaUsuario());
        assertTrue(salida().contains("java.lang.IllegalStateException: boom"));
    }

    private String salida() {
        return consola.toString(StandardCharsets.UTF_8);
    }
}
