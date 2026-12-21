package com.tecnoweb.correo.core.email;

import com.tecnoweb.correo.core.logging.Logger;
import java.time.Duration;
import java.time.Instant;
import java.util.Queue;
import java.util.concurrent.ConcurrentLinkedQueue;
import java.util.function.Supplier;

/**
 * Envía con el enviador real y, si el error es temporal, deja el correo en una cola en memoria que se reintenta
 * cada {@link #ESPERA} hasta {@link #MAXIMO_DE_INTENTOS} veces. El correo se conserva completo (incluido su
 * Message-ID y sus archivos), así el hilo de un ticket no se rompe aunque el primer envío salga tarde. Un error
 * permanente o el último intento fallido se descartan y se registran en el log. Si el servicio se reinicia, la cola
 * se pierde: lo ya guardado en la base no.
 */
public class ColaDeReintentos implements EnviadorDeCorreo {
    public static final int MAXIMO_DE_INTENTOS = 5;
    public static final Duration ESPERA = Duration.ofSeconds(15);

    /** Un correo que no salió y espera su siguiente intento. */
    private static class CorreoPendiente {
        final CorreoSaliente correo;
        int intentos = 1;
        Instant proximoIntento;

        CorreoPendiente(CorreoSaliente correo, Instant proximoIntento) {
            this.correo = correo;
            this.proximoIntento = proximoIntento;
        }
    }

    private final EnviadorDeCorreo enviador;
    private final Logger logger;
    private final Supplier<Instant> reloj;
    private final Queue<CorreoPendiente> pendientes = new ConcurrentLinkedQueue<>();

    public ColaDeReintentos(EnviadorDeCorreo enviador, Logger logger) {
        this(enviador, logger, Instant::now);
    }

    ColaDeReintentos(EnviadorDeCorreo enviador, Logger logger, Supplier<Instant> reloj) {
        this.enviador = enviador;
        this.logger = logger;
        this.reloj = reloj;
    }

    @Override
    public ResultadoEnvio enviar(String destinatario, String asunto, String cuerpoHtml) {
        return enviar(new CorreoSaliente(destinatario, asunto, cuerpoHtml, null));
    }

    @Override
    public ResultadoEnvio enviar(String destinatario, String asunto, String cuerpoHtml, String enRespuestaA) {
        return enviar(new CorreoSaliente(destinatario, asunto, cuerpoHtml, enRespuestaA));
    }

    @Override
    public ResultadoEnvio enviar(CorreoSaliente correo) {
        ResultadoEnvio resultado = enviador.enviar(correo);
        if (resultado.estado() == ResultadoEnvio.Estado.ERROR_TRANSITORIO) {
            pendientes.add(new CorreoPendiente(correo, reloj.get().plus(ESPERA)));
            logger.advertir("el correo para " + correo.destinatario() + " no salió; se reintentará en "
                    + ESPERA.toSeconds() + " s (" + resultado.mensajeError() + ")");
        }
        return resultado;
    }

    /** Reintenta los correos cuyo momento ya llegó. Nunca lanza: lo ejecuta un planificador. */
    public void reintentar() {
        try {
            Instant ahora = reloj.get();
            for (CorreoPendiente pendiente : pendientes) {
                if (!pendiente.proximoIntento.isAfter(ahora)) {
                    reintentar(pendiente, ahora);
                }
            }
        } catch (RuntimeException ex) {
            logger.error("Falló la revisión de la cola de reintentos: " + ex.getMessage(), ex);
        }
    }

    public int cantidadPendiente() {
        return pendientes.size();
    }

    private void reintentar(CorreoPendiente pendiente, Instant ahora) {
        ResultadoEnvio resultado = enviador.enviar(pendiente.correo);
        if (resultado.esExitoso()) {
            pendientes.remove(pendiente);
            logger.exito("correo para " + pendiente.correo.destinatario() + " enviado en el intento "
                    + (pendiente.intentos + 1));
            return;
        }
        pendiente.intentos++;
        pendiente.proximoIntento = ahora.plus(ESPERA);
        if (resultado.esErrorPermanente() || pendiente.intentos >= MAXIMO_DE_INTENTOS) {
            pendientes.remove(pendiente);
            logger.error("se descarta el correo para " + pendiente.correo.destinatario() + " tras "
                    + pendiente.intentos + " intentos: " + resultado.mensajeError());
        }
    }
}
