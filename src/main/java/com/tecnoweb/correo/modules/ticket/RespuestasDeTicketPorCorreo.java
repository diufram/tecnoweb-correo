package com.tecnoweb.correo.modules.ticket;

import com.tecnoweb.correo.core.comandos.Respuesta;
import com.tecnoweb.correo.core.email.CorreoRecibido;
import com.tecnoweb.correo.core.email.ManejadorDeRespuestaDeHilo;
import com.tecnoweb.correo.core.models.Ticket;
import com.tecnoweb.correo.core.models.Usuario;
import com.tecnoweb.correo.core.validacion.ErrorValidacion;
import java.util.Map;
import java.util.Optional;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Reconoce la respuesta de un solicitante al hilo de su ticket y la guarda como un mensaje más del ticket.
 * Un correo es respuesta del ticket si su {@code In-Reply-To} o sus {@code References} traen el Message-ID del hilo
 * ({@code ticket.correo_hilo}) o, si no, si el asunto trae el código del ticket y lo escribe su propio solicitante.
 * El personal de plataforma no usa este camino: responde con comandos.
 */
public class RespuestasDeTicketPorCorreo implements ManejadorDeRespuestaDeHilo {
    private static final Pattern CODIGO_EN_EL_ASUNTO = Pattern.compile("TCK-\\d{7}");
    private static final String SIN_TEXTO = "(El solicitante envió un adjunto sin texto.)";

    private final TicketServicio servicio;

    public RespuestasDeTicketPorCorreo(TicketServicio servicio) {
        this.servicio = servicio;
    }

    @Override
    public Resultado intentar(CorreoRecibido correo) {
        Optional<Usuario> remitente = Usuario.buscarPorCorreo(correo.remitente());
        if (remitente.filter(usuario -> usuario.getRol().isEsInterno()).isPresent()) {
            return Resultado.NO_CORRESPONDE;
        }
        Optional<Ticket> ticket = porCabeceras(correo);
        if (ticket.isEmpty()) {
            ticket = porCodigoDelAsunto(correo, remitente);
        }
        if (ticket.isEmpty()) {
            return Resultado.NO_CORRESPONDE;
        }
        String texto = textoDe(correo);
        TicketServicio.RespuestaGuardada guardada = servicio.registrarRespuestaDeCliente(ticket.get(),
                remitente.orElse(null), correo.remitente(), texto, correo.adjuntos());
        if (guardada.ticketCerrado()) {
            return Resultado.guardadoConRespuesta(new Respuesta.Mensaje(
                    "Ticket " + guardada.ticket().getCodigo() + " cerrado",
                    "Recibimos tu mensaje, pero el ticket " + guardada.ticket().getCodigo()
                            + " ya está cerrado y no se reabre. Si todavía necesitas ayuda, abre un ticket nuevo "
                            + "con INSERT_TICKET."));
        }
        return Resultado.guardado();
    }

    /** El Message-ID del hilo puede venir en {@code In-Reply-To} o entre los {@code References}. */
    private Optional<Ticket> porCabeceras(CorreoRecibido correo) {
        for (String nombre : new String[] {"In-Reply-To", "References"}) {
            String valor = correo.cabecera(nombre).orElse("");
            for (String id : valor.split("\\s+")) {
                if (!id.isBlank()) {
                    Optional<Ticket> ticket = Ticket.buscarPorCorreoHilo(id.trim());
                    if (ticket.isPresent()) {
                        return ticket;
                    }
                }
            }
        }
        return Optional.empty();
    }

    /** Un código en el asunto es fácil de adivinar, así que solo vale si lo escribe el solicitante del ticket. */
    private Optional<Ticket> porCodigoDelAsunto(CorreoRecibido correo, Optional<Usuario> remitente) {
        Matcher codigo = CODIGO_EN_EL_ASUNTO.matcher(correo.asunto() == null ? "" : correo.asunto());
        if (!codigo.find() || remitente.isEmpty()) {
            return Optional.empty();
        }
        return Ticket.buscarPorCodigo(codigo.group())
                .filter(ticket -> remitente.get().getCi().equals(ticket.getSolicitanteCi()));
    }

    private String textoDe(CorreoRecibido correo) {
        String texto = TextoDeRespuesta.sinCitas(correo.cuerpo());
        if (texto.isBlank()) {
            texto = correo.adjuntos().isEmpty() ? correo.cuerpo().trim() : SIN_TEXTO;
        }
        if (texto.isBlank()) {
            throw new ErrorValidacion(Map.of("cuerpo del correo", "es obligatorio"));
        }
        return texto;
    }
}
