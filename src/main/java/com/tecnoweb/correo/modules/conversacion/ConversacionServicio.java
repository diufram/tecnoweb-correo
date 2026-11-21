package com.tecnoweb.correo.modules.conversacion;

import com.tecnoweb.correo.core.comandos.ErrorComando;
import com.tecnoweb.correo.core.database.models.Conversacion;
import com.tecnoweb.correo.core.database.models.Mensaje;
import com.tecnoweb.correo.core.database.models.Ticket;
import com.tecnoweb.correo.core.dto.ComandoDTO;
import com.tecnoweb.correo.core.dto.RespuestaDTO;
import com.tecnoweb.correo.modules.faq.FaqRepositorio;
import com.tecnoweb.correo.modules.ticket.TicketRepositorio;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Collectors;

public class ConversacionServicio {
    private static final List<String> ESTADOS = List.of("abierta", "resuelta", "escalada");
    private static final String[] ENCABEZADO_LISTA = {"Id", "Correo remitente", "Estado", "FAQ usada", "Ticket", "Fecha"};
    private static final String[] ENCABEZADO_MENSAJES = {"Fecha", "Emisor", "Mensaje"};
    private static final DateTimeFormatter FORMATO_FECHA = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss");

    private final ConversacionRepositorio conversaciones;
    private final TicketRepositorio tickets;
    private final FaqRepositorio faqs;

    public ConversacionServicio(ConversacionRepositorio conversaciones, TicketRepositorio tickets,
            FaqRepositorio faqs) {
        this.conversaciones = conversaciones;
        this.tickets = tickets;
        this.faqs = faqs;
    }

    public RespuestaDTO listar(ComandoDTO comando) {
        comando.verificarCantidad(2);
        Optional<String> estado = comando.campo(0, "estado").opcional().texto();
        Optional<Long> faqId = comando.campo(1, "faq_id").opcional().entero();
        if (estado.isPresent() && !ESTADOS.contains(estado.get())) {
            throw new ErrorComando("El estado '" + estado.get() + "' no es válido. Estados válidos: "
                    + String.join(", ", ESTADOS) + ".");
        }
        if (faqId.isPresent() && faqs.buscarPorId(faqId.get()).isEmpty()) {
            throw new ErrorComando("No se encontró la FAQ con id " + faqId.get() + ".");
        }

        List<Conversacion> encontradas = conversaciones.listar().stream()
                .filter(conversacion -> estado.map(conversacion.getEstado()::equals).orElse(true))
                .filter(conversacion -> faqId.map(id -> conversacion.getFaq() != null
                        && conversacion.getFaq().getId().equals(id)).orElse(true))
                .toList();
        Map<Long, Long> ticketPorConversacion = tickets.listar().stream()
                .collect(Collectors.toMap(ticket -> ticket.getConversacion().getId(), Ticket::getId));
        return armarListado("Conversaciones", encontradas, ticketPorConversacion);
    }

    public RespuestaDTO mostrar(ComandoDTO comando) {
        comando.verificarCantidad(1);
        long conversacionId = comando.campo(0, "conversacion_id").entero();
        Conversacion conversacion = conversaciones.buscarPorId(conversacionId)
                .orElseThrow(() -> new ErrorComando("No se encontró la conversación " + conversacionId + "."));
        List<Mensaje> mensajes = conversaciones.listarMensajes(conversacionId);
        Optional<Ticket> ticket = tickets.buscarPorConversacion(conversacionId);
        return armarDetalle(conversacion, mensajes, ticket);
    }

    private static RespuestaDTO armarListado(String titulo, List<Conversacion> lista, Map<Long, Long> tickets) {
        List<String[]> filas = new ArrayList<>();
        filas.add(ENCABEZADO_LISTA);
        for (Conversacion conversacion : lista) {
            filas.add(new String[] {
                    String.valueOf(conversacion.getId()),
                    conversacion.getCorreoRemitente(),
                    conversacion.getEstado(),
                    conversacion.getFaq() == null ? "" : conversacion.getFaq().getPregunta(),
                    tickets.containsKey(conversacion.getId()) ? String.valueOf(tickets.get(conversacion.getId())) : "",
                    conversacion.getFechaCreacion().format(FORMATO_FECHA)
            });
        }
        return new RespuestaDTO(titulo, filas.toArray(new String[0][]), null);
    }

    private static RespuestaDTO armarDetalle(Conversacion conversacion, List<Mensaje> mensajes,
            Optional<Ticket> ticket) {
        List<String[]> filas = new ArrayList<>();
        filas.add(ENCABEZADO_MENSAJES);
        for (Mensaje mensaje : mensajes) {
            filas.add(new String[] {
                    mensaje.getFechaCreacion().format(FORMATO_FECHA), mensaje.getEmisor(), mensaje.getContenido()
            });
        }
        Map<String, String> resumen = new LinkedHashMap<>();
        resumen.put("Correo remitente", conversacion.getCorreoRemitente());
        resumen.put("Estado", conversacion.getEstado());
        resumen.put("FAQ usada", conversacion.getFaq() == null ? "" : conversacion.getFaq().getPregunta());
        resumen.put("Ticket", ticket.map(encontrado -> String.valueOf(encontrado.getId())).orElse(""));
        resumen.put("Fecha", conversacion.getFechaCreacion().format(FORMATO_FECHA));
        RespuestaDTO respuesta = new RespuestaDTO("Conversación " + conversacion.getId(),
                filas.toArray(new String[0][]), null);
        respuesta.setCamposResumen(resumen);
        return respuesta;
    }
}
