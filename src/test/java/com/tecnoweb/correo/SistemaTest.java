package com.tecnoweb.correo;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.tecnoweb.correo.core.comandos.Respuesta;
import com.tecnoweb.correo.core.email.gmail.ProveedorGmail;
import com.tecnoweb.correo.core.email.propio.ProveedorPropio;
import com.tecnoweb.correo.core.errores.ErrorAplicacion;
import com.tecnoweb.correo.core.errores.ManejadorErrorInesperado;
import com.tecnoweb.correo.core.llm.ClienteGroq;
import com.tecnoweb.correo.core.logging.Logger;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

class SistemaTest {
    private final Logger logger = new Logger("TEST", List.of());
    private final List<Sistema> sistemasCreados = new ArrayList<>();

    @AfterEach
    void cerrarLasConexiones() {
        sistemasCreados.forEach(sistema -> sistema.conexion().close());
    }

    private Sistema construir(String proveedor) {
        Sistema sistema = Sistema.construir(entorno(proveedor)::get, logger);
        sistemasCreados.add(sistema);
        return sistema;
    }

    @Test
    void armaElSistemaCompletoYLaAyudaListaLosComandosDelModuloDeUsuario() {
        Sistema sistema = construir("propio");

        Respuesta.Tabla ayuda = (Respuesta.Tabla) sistema.procesador().procesar("HELP[]", "", "cualquiera@correo.com");

        assertTrue(ayuda.filas().stream().anyMatch(fila -> fila.get(0).equals("REGISTRAR_SOLICITANTE")));
        assertTrue(ayuda.filas().stream().anyMatch(fila -> fila.get(0).equals("LISTAR_USUARIO")));
        assertInstanceOf(ProveedorPropio.class, sistema.correo());
        assertInstanceOf(ClienteGroq.class, sistema.asistente());
        assertNotNull(sistema.servicioDeCorreo());
    }

    @Test
    void elIntervaloDeRevisionDelBuzonEsOpcionalYDebeSerPositivo() {
        assertEquals(5, Main.intervaloEnSegundos(Map.<String, String>of()::get));
        assertEquals(30, Main.intervaloEnSegundos(Map.of("MAIL_INTERVALO_SEGUNDOS", " 30 ")::get));
        assertThrows(IllegalArgumentException.class,
                () -> Main.intervaloEnSegundos(Map.of("MAIL_INTERVALO_SEGUNDOS", "0")::get));
        assertThrows(IllegalArgumentException.class,
                () -> Main.intervaloEnSegundos(Map.of("MAIL_INTERVALO_SEGUNDOS", "rápido")::get));
    }

    @Test
    void elProveedorDeCorreoSeEligeConLaConfiguracion() {
        assertInstanceOf(ProveedorGmail.class, construir("gmail").correo());
    }

    @Test
    void elManejadorDeErroresTraduceUnErrorDeNegocioAlMensajeDelUsuario() {
        Sistema sistema = construir("propio");

        assertEquals("El correo ya existe.",
                sistema.manejadorDeErrores().manejar(new ErrorAplicacion("El correo ya existe."))
                        .mensajeParaUsuario().orElseThrow());
        assertEquals(ManejadorErrorInesperado.MENSAJE_PARA_USUARIO,
                sistema.manejadorDeErrores().manejar(new IllegalStateException("x")).mensajeParaUsuario().orElseThrow());
    }

    @Test
    void unProveedorDeCorreoDesconocidoSeRechazaAlConstruir() {
        assertThrows(IllegalArgumentException.class, () -> Sistema.construir(entorno("yahoo")::get, logger));
    }

    private Map<String, String> entorno(String proveedor) {
        Map<String, String> entorno = new HashMap<>();
        entorno.put("MAIL_PROVIDER", proveedor);
        entorno.put("MAIL_HOST", "localhost");
        entorno.put("MAIL_EMAIL", "mesa@tecnoweb.org.bo");
        entorno.put("MAIL_USER", "usuario");
        entorno.put("MAIL_PASS", "clave");
        entorno.put("MAIL_PORT_POP3", "110");
        entorno.put("MAIL_PORT_SMTP", "25");
        entorno.put("GMAIL_ADDRESS", "mesa@gmail.com");
        entorno.put("GMAIL_APP_PASSWORD", "abcd efgh ijkl mnop");
        return entorno;
    }
}
