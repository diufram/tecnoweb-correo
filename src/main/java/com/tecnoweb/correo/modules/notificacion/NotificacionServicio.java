package com.tecnoweb.correo.modules.notificacion;

import com.tecnoweb.correo.core.database.models.Notificacion;
import com.tecnoweb.correo.core.database.models.Ticket;
import com.tecnoweb.correo.core.database.models.Usuario;
import com.tecnoweb.correo.core.dto.ComandoDTO;
import com.tecnoweb.correo.core.dto.RespuestaDTO;
import com.tecnoweb.correo.core.email.SmtpServicio;
import com.tecnoweb.correo.core.logging.Bitacora;
import com.tecnoweb.correo.modules.asignacion.AsignacionRepositorio;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class NotificacionServicio {
    public static final String TICKET_CREADO = "ticket_creado";
    public static final String TICKET_ASIGNADO = "ticket_asignado";
    public static final String RESPUESTA_TECNICO = "respuesta_tecnico";
    public static final String RESPUESTA_SOLICITANTE = "respuesta_solicitante";
    public static final String TICKET_RESUELTO = "ticket_resuelto";
    public static final String TICKET_CERRADO = "ticket_cerrado";

    private static final String ORIGEN_LOG = "NOTIFICACION";
    private static final String[] ENCABEZADO = { "Id", "Ticket", "Destinatario", "Asunto", "Fecha" };
    private static final DateTimeFormatter FORMATO_FECHA = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss");

    private final NotificacionRepositorio repositorio;
    private final AsignacionRepositorio asignaciones;
    private final SmtpServicio smtpServicio;

    public NotificacionServicio(NotificacionRepositorio repositorio, AsignacionRepositorio asignaciones,
            SmtpServicio smtpServicio) {
        this.repositorio = repositorio;
        this.asignaciones = asignaciones;
        this.smtpServicio = smtpServicio;
    }

    public void notificar(Ticket ticket, String evento, String detalle) {
        String asunto = "[Ticket #" + ticket.getId() + "] " + ticket.getAsunto();
        String cuerpo = armarCuerpo(ticket, evento, detalle);
        for (String destinatario : destinatarios(ticket, evento)) {
            Notificacion notificacion = new Notificacion();
            notificacion.setTicket(ticket);
            notificacion.setAsunto(asunto);
            notificacion.setCuerpo(cuerpo);
            notificacion.setDestinatarioCorreo(destinatario);
            repositorio.crear(notificacion);
            enviar(destinatario, asunto, cuerpo);
        }
    }

    public RespuestaDTO listar(ComandoDTO comando) {
        comando.verificarCantidad(1);
        Optional<Long> ticketId = comando.campo(0, "ticket_id").opcional().entero();
        List<Notificacion> notificaciones = ticketId.isPresent()
                ? repositorio.listarPorTicket(ticketId.get())
                : repositorio.listar();
        return armarRespuesta("Notificaciones", notificaciones);
    }

    private List<String> destinatarios(Ticket ticket, String evento) {
        List<String> correos = new ArrayList<>();
        boolean paraSolicitante = !evento.equals(RESPUESTA_SOLICITANTE) && !evento.equals(TICKET_CERRADO);
        boolean paraTecnico = evento.equals(TICKET_ASIGNADO) || evento.equals(RESPUESTA_SOLICITANTE)
                || evento.equals(TICKET_CERRADO);
        if (paraSolicitante) {
            correos.add(ticket.getSolicitante().getCorreo());
        }
        if (paraTecnico) {
            asignaciones.buscarTecnicoActivo(ticket.getId()).map(Usuario::getCorreo).ifPresent(correos::add);
        }
        return correos;
    }

    private static String armarCuerpo(Ticket ticket, String evento, String detalle) {
        String que = switch (evento) {
            case TICKET_CREADO -> "Tu ticket fue creado.";
            case TICKET_ASIGNADO -> "El ticket fue asignado a un técnico.";
            case RESPUESTA_TECNICO -> "El técnico respondió tu ticket.";
            case RESPUESTA_SOLICITANTE -> "El solicitante respondió el ticket.";
            case TICKET_RESUELTO -> "Tu ticket fue resuelto. Si quedó solucionado, ciérralo con CERRAR_TICKET["
                    + ticket.getId() + "].";
            case TICKET_CERRADO -> "El solicitante cerró el ticket.";
            default -> throw new IllegalArgumentException("Evento de notificación desconocido: " + evento);
        };
        String texto = detalle.isEmpty() ? "" : "\nMensaje: " + detalle + "\n";
        return que + "\n\nTicket: #" + ticket.getId() + "\nAsunto: " + ticket.getAsunto() + "\nEstado: "
                + ticket.getEstado() + "\n" + texto
                + "\nEste correo es solo informativo, no respondas a él. Para responder el ticket usa: "
                + "RESPONDER_TICKET[" + ticket.getId() + ", \"...\"]";
    }

    private void enviar(String destinatario, String asunto, String cuerpo) {
        try {
            smtpServicio.enviarNotificacion(destinatario, asunto, cuerpo);
        } catch (RuntimeException ex) {
            Bitacora.error(ORIGEN_LOG, "enviar: no se pudo enviar la notificación a " + destinatario
                    + ". Detalle: " + ex.getMessage(), ex);
        }
    }

    private static RespuestaDTO armarRespuesta(String titulo, List<Notificacion> notificaciones) {
        List<String[]> filas = new ArrayList<>();
        filas.add(ENCABEZADO);
        for (Notificacion notificacion : notificaciones) {
            filas.add(new String[] {
                    String.valueOf(notificacion.getId()),
                    String.valueOf(notificacion.getTicket().getId()),
                    notificacion.getDestinatarioCorreo(),
                    notificacion.getAsunto(),
                    notificacion.getFechaCreacion().format(FORMATO_FECHA)
            });
        }
        return new RespuestaDTO(titulo, filas.toArray(new String[0][]), null);
    }
}
