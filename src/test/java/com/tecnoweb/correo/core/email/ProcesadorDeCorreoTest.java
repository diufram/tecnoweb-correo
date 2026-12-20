package com.tecnoweb.correo.core.email;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.tecnoweb.correo.core.comandos.ErrorComando;
import com.tecnoweb.correo.core.comandos.ProcesadorDeComandos;
import com.tecnoweb.correo.core.comandos.Respuesta;
import com.tecnoweb.correo.core.errores.ManejadorDeError;
import com.tecnoweb.correo.core.errores.ManejadorDeErrores;
import com.tecnoweb.correo.core.errores.ManejadorErrorAplicacion;
import com.tecnoweb.correo.core.errores.ManejadorErrorInesperado;
import com.tecnoweb.correo.core.errores.ResultadoManejo;
import com.tecnoweb.correo.core.logging.Logger;
import com.tecnoweb.correo.utils.PlantillaHtml;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import org.junit.jupiter.api.Test;

class ProcesadorDeCorreoTest {
    private static final Logger LOGGER = new Logger("TEST", List.of());

    /** Error que pide reintentar, como haría un manejador de base de datos caída. */
    private static class ErrorReintentable extends RuntimeException {
    }

    private final ProcesadorDeComandos comandos = mock(ProcesadorDeComandos.class);
    private final PlantillaHtml plantilla = new PlantillaHtml();
    private final ManejadorDeErrores manejadorDeErrores = new ManejadorDeErrores(List.of(
            new ManejadorDeError<ErrorReintentable>() {
                @Override
                public Class<ErrorReintentable> tipoDeError() {
                    return ErrorReintentable.class;
                }

                @Override
                public ResultadoManejo manejar(ErrorReintentable error, Logger logger) {
                    return ResultadoManejo.reintentarEnSilencio();
                }
            },
            new ManejadorErrorAplicacion(),
            new ManejadorErrorInesperado()), LOGGER);

    private final EnviadorFalso enviador = new EnviadorFalso();
    private final ProcesadorDeCorreo procesador = new ProcesadorDeCorreo(comandos, manejadorDeErrores, plantilla,
            proveedor("mesa@tecnoweb.org.bo", enviador), LOGGER);

    @Test
    void unComandoValidoRespondeConSuResultadoAlRemitente() {
        when(comandos.procesar("HELP[]", "", "ana@correo.com"))
                .thenReturn(new Respuesta.Mensaje("Ayuda de Comandos", "x"));

        procesador.procesar(correo("<1@x>", "ana@correo.com", "HELP[]"));

        assertEquals(1, enviador.enviados.size());
        assertEquals("ana@correo.com", enviador.enviados.get(0).destinatario());
        assertEquals(plantilla.asuntoDe(new Respuesta.Mensaje("Ayuda de Comandos", "x")),
                enviador.enviados.get(0).asunto());
    }

    @Test
    void unComandoMalEscritoRespondeConElErrorEnVezDeIgnorarlo() {
        when(comandos.procesar(anyString(), anyString(), anyString()))
                .thenThrow(new ErrorComando("Falta cerrar ']' en el comando 'LISTAR_USUARIO'."));

        procesador.procesar(correo("<1@x>", "ana@correo.com", "LISTAR_USUARIO["));

        assertEquals(1, enviador.enviados.size());
        assertEquals(plantilla.asuntoDeError(), enviador.enviados.get(0).asunto());
        assertTrue(enviador.enviados.get(0).html().contains("Falta cerrar"));
    }

    @Test
    void unErrorInesperadoRespondeConElMensajeGenerico() {
        when(comandos.procesar(anyString(), anyString(), anyString())).thenThrow(new IllegalStateException("bug"));

        procesador.procesar(correo("<1@x>", "ana@correo.com", "HELP[]"));

        assertTrue(enviador.enviados.get(0).html().contains("inténtalo nuevamente"));
    }

    @Test
    void unCorreoAutomaticoODelPropioSistemaSeDescartaSinEjecutarNiResponder() {
        procesador.procesar(correo("<1@x>", "mesa@tecnoweb.org.bo", "HELP[]"));
        procesador.procesar(correo("<2@x>", "mailer-daemon@tecnoweb.org.bo", "Undelivered"));

        verify(comandos, never()).procesar(anyString(), anyString(), anyString());
        assertEquals(0, enviador.enviados.size());
    }

    @Test
    void siElErrorPideReintentarSeRelanzaParaQueElCorreoSigaEnElBuzon() {
        when(comandos.procesar(anyString(), anyString(), anyString())).thenThrow(new ErrorReintentable());

        assertThrows(ErrorReintentable.class, () -> procesador.procesar(correo("<1@x>", "ana@correo.com", "HELP[]")));
        assertEquals(0, enviador.enviados.size());
    }

    @Test
    void siFallaElEnvioElCorreoIgualSeDaPorProcesado() {
        enviador.resultado = ResultadoEnvio.errorTransitorio("sin conexión");
        when(comandos.procesar(anyString(), anyString(), anyString())).thenReturn(new Respuesta.Mensaje("Ok", ""));

        procesador.procesar(correo("<1@x>", "ana@correo.com", "HELP[]"));

        assertEquals(1, enviador.enviados.size());
    }

    @Test
    void unCorreoYaProcesadoEnEstaEjecucionNoRepiteElComando() {
        when(comandos.procesar(anyString(), anyString(), anyString())).thenReturn(new Respuesta.Mensaje("Ok", ""));

        procesador.procesar(correo("<1@x>", "ana@correo.com", "DESACTIVAR_USUARIO[ci=\"1\"]"));
        procesador.procesar(correo("<1@x>", "ana@correo.com", "DESACTIVAR_USUARIO[ci=\"1\"]"));

        verify(comandos, times(1)).procesar(anyString(), anyString(), anyString());
        assertEquals(1, enviador.enviados.size());
    }

    @Test
    void elMismoCorreoSeTrataIgualConCualquierProveedor() {
        when(comandos.procesar("HELP[]", "", "ana@correo.com")).thenReturn(new Respuesta.Mensaje("Ayuda", ""));
        EnviadorFalso deGmail = new EnviadorFalso();
        EnviadorFalso dePropio = new EnviadorFalso();
        ServicioDeCorreo gmail = servicio(proveedor("mesa@gmail.com", deGmail));
        ServicioDeCorreo propio = servicio(proveedor("mesa@tecnoweb.org.bo", dePropio));

        gmail.revisarBuzon();
        propio.revisarBuzon();

        assertEquals(deGmail.enviados, dePropio.enviados);
        assertEquals(1, deGmail.enviados.size());
    }

    @Test
    void elServicioNoLanzaAunqueFalleLaLectura() {
        ProveedorDeCorreo roto = mock(ProveedorDeCorreo.class);
        LectorDeCorreo lector = mock(LectorDeCorreo.class);
        when(roto.lector()).thenReturn(lector);
        org.mockito.Mockito.doThrow(new IllegalStateException("buzón caído")).when(lector).leerPendientes(any());

        new ServicioDeCorreo(roto, procesador, LOGGER).revisarBuzon();
    }

    private ServicioDeCorreo servicio(ProveedorDeCorreo proveedor) {
        return new ServicioDeCorreo(proveedor,
                new ProcesadorDeCorreo(comandos, manejadorDeErrores, plantilla, proveedor, LOGGER), LOGGER);
    }

    private static CorreoRecibido correo(String id, String remitente, String asunto) {
        return new CorreoRecibido(id, remitente, asunto, "");
    }

    /** Proveedor de prueba cuyo buzón tiene un solo correo HELP[] de ana@correo.com. */
    private static ProveedorDeCorreo proveedor(String correoDelSistema, EnviadorDeCorreo enviador) {
        return new ProveedorDeCorreo() {
            @Override
            public LectorDeCorreo lector() {
                return new LectorDeCorreo() {
                    @Override
                    public void leerPendientes(Consumer<CorreoRecibido> alRecibir) {
                        alRecibir.accept(correo("<buzon@x>", "ana@correo.com", "HELP[]"));
                    }

                    @Override
                    public int contarPendientes() {
                        return 1;
                    }
                };
            }

            @Override
            public EnviadorDeCorreo enviador() {
                return enviador;
            }

            @Override
            public String correoDelSistema() {
                return correoDelSistema;
            }
        };
    }

    private record Enviado(String destinatario, String asunto, String html) {
    }

    private static class EnviadorFalso implements EnviadorDeCorreo {
        private final List<Enviado> enviados = new ArrayList<>();
        private ResultadoEnvio resultado = ResultadoEnvio.exito();

        @Override
        public ResultadoEnvio enviar(String destinatario, String asunto, String cuerpoHtml) {
            enviados.add(new Enviado(destinatario, asunto, cuerpoHtml));
            return resultado;
        }
    }
}
