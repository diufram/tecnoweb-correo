package com.tecnoweb.correo.modules.ticket;

import com.tecnoweb.correo.core.comandos.ErrorComando;
import com.tecnoweb.correo.core.database.models.Categoria;
import com.tecnoweb.correo.core.database.models.Conversacion;
import com.tecnoweb.correo.core.database.models.Ticket;
import com.tecnoweb.correo.core.database.models.Usuario;
import com.tecnoweb.correo.core.dto.ComandoDTO;
import com.tecnoweb.correo.core.dto.RespuestaDTO;
import com.tecnoweb.correo.modules.asignacion.AsignacionRepositorio;
import com.tecnoweb.correo.modules.categoria.CategoriaRepositorio;
import com.tecnoweb.correo.modules.conversacion.ConversacionRepositorio;
import com.tecnoweb.correo.modules.notificacion.NotificacionServicio;
import com.tecnoweb.correo.modules.rol.RolSistema;
import com.tecnoweb.correo.modules.usuario.UsuarioRepositorio;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

public class TicketServicio {
    private static final String[] ENCABEZADO = {"Ticket", "Asunto", "Estado", "Conversación", "Categoría",
        "Fecha resuelto"};
    private static final DateTimeFormatter FORMATO_FECHA = DateTimeFormatter.ofPattern("yyyy-MM-dd'T'HH:mm:ss");
    private static final String SIN_PERMISO = "No tienes permiso sobre este ticket.";

    private final TicketRepositorio tickets;
    private final ConversacionRepositorio conversaciones;
    private final UsuarioRepositorio usuarios;
    private final AsignacionRepositorio asignaciones;
    private final CategoriaRepositorio categorias;
    private final NotificacionServicio notificaciones;

    public TicketServicio(TicketRepositorio tickets, ConversacionRepositorio conversaciones,
            UsuarioRepositorio usuarios, AsignacionRepositorio asignaciones, CategoriaRepositorio categorias,
            NotificacionServicio notificaciones) {
        this.tickets = tickets;
        this.conversaciones = conversaciones;
        this.usuarios = usuarios;
        this.asignaciones = asignaciones;
        this.categorias = categorias;
        this.notificaciones = notificaciones;
    }

    public RespuestaDTO crear(ComandoDTO comando) {
        comando.verificarCantidad(3);
        long conversacionId = comando.campo(0, "conversacion_id").entero();
        String asunto = comando.campo(1, "asunto").texto();
        String descripcion = comando.campo(2, "descripcion").texto();
        String remitente = comando.getRemitente();
        Conversacion conversacion = conversaciones.buscarPorId(conversacionId)
                .filter(candidata -> candidata.getCorreoRemitente().equalsIgnoreCase(remitente))
                .orElseThrow(() -> new ErrorComando("No se encontró la conversación " + conversacionId + "."));
        if (conversacion.getEstado().equals("escalada")) {
            throw new ErrorComando("La conversación ya tiene un ticket.");
        }
        if (conversacion.getEstado().equals("resuelta")) {
            throw new ErrorComando("La conversación ya fue marcada como resuelta y no puede escalarse.");
        }
        Usuario solicitante = usuarios.buscarPorCorreo(remitente).orElseThrow(() -> new ErrorComando(
                "Solo los docentes y estudiantes registrados pueden crear tickets. "
                        + "Si no tienes cuenta usa REGISTRAR_SOLICITANTE[...]."));

        Ticket ticket = new Ticket();
        ticket.setConversacion(conversacion);
        ticket.setSolicitante(solicitante);
        ticket.setAsunto(asunto);
        ticket.setDescripcion(descripcion);
        ticket.setEstado("nuevo");
        tickets.crear(ticket);
        notificaciones.notificar(ticket, NotificacionServicio.TICKET_CREADO, "");
        return armarRespuesta("Ticket Creado", List.of(ticket));
    }

    public RespuestaDTO responder(ComandoDTO comando) {
        comando.verificarCantidad(2);
        long ticketId = comando.campo(0, "ticket_id").entero();
        String texto = comando.campo(1, "texto").texto();
        Ticket ticket = tickets.buscarPorId(ticketId)
                .orElseThrow(() -> new ErrorComando("No se encontró el ticket con id " + ticketId + "."));
        if (ticket.getEstado().equals("resuelto") || ticket.getEstado().equals("cerrado")) {
            throw new ErrorComando("El ticket está " + ticket.getEstado() + " y no admite respuestas.");
        }
        Usuario remitente = usuarios.buscarPorCorreo(comando.getRemitente())
                .orElseThrow(() -> new ErrorComando(SIN_PERMISO));
        String emisor = remitente.getRol().getNombre().toLowerCase(Locale.ROOT);
        boolean esTecnico = remitente.getRol().getNombre().equals(RolSistema.TECNICO.name());
        if (esTecnico && ticket.getEstado().equals("nuevo")) {
            throw new ErrorComando("El ticket aún no tiene técnico asignado.");
        }
        boolean autorizado = esTecnico
                ? asignaciones.esTecnicoAsignado(ticketId, comando.getRemitente())
                : ticket.getSolicitante().getId().equals(remitente.getId());
        if (!autorizado) {
            throw new ErrorComando(SIN_PERMISO);
        }

        tickets.registrarRespuesta(ticketId, emisor, texto);
        ticket.setEstado(esTecnico ? "pendiente" : "en_proceso");
        notificaciones.notificar(ticket,
                esTecnico ? NotificacionServicio.RESPUESTA_TECNICO : NotificacionServicio.RESPUESTA_SOLICITANTE,
                texto);
        return armarRespuesta("Respuesta Enviada", List.of(ticket));
    }

    public RespuestaDTO clasificar(ComandoDTO comando) {
        comando.verificarCantidad(2);
        long ticketId = comando.campo(0, "ticket_id").entero();
        long categoriaId = comando.campo(1, "categoria_id").entero();
        Ticket ticket = tickets.buscarPorId(ticketId)
                .orElseThrow(() -> new ErrorComando("No se encontró el ticket con id " + ticketId + "."));
        if (!asignaciones.esTecnicoAsignado(ticketId, comando.getRemitente())) {
            throw new ErrorComando(SIN_PERMISO);
        }
        if (ticket.getEstado().equals("cerrado")) {
            throw new ErrorComando("El ticket está cerrado y no admite cambios.");
        }
        Categoria categoria = categorias.buscarPorId(categoriaId)
                .orElseThrow(() -> new ErrorComando("No se encontró la categoría con id " + categoriaId + "."));
        if (!categoria.isActivo()) {
            throw new ErrorComando("La categoría '" + categoria.getNombre() + "' está inactiva.");
        }

        tickets.clasificar(ticketId, categoriaId);
        ticket.setCategoria(categoria);
        return armarRespuesta("Ticket Clasificado", List.of(ticket));
    }

    public RespuestaDTO resolver(ComandoDTO comando) {
        comando.verificarCantidad(1);
        long ticketId = comando.campo(0, "ticket_id").entero();
        Ticket ticket = tickets.buscarPorId(ticketId)
                .orElseThrow(() -> new ErrorComando("No se encontró el ticket con id " + ticketId + "."));
        if (!asignaciones.esTecnicoAsignado(ticketId, comando.getRemitente())) {
            throw new ErrorComando(SIN_PERMISO);
        }
        if (!List.of("asignado", "en_proceso", "pendiente").contains(ticket.getEstado())) {
            throw new ErrorComando("Solo se puede resolver un ticket asignado, en proceso o pendiente.");
        }

        tickets.resolver(ticketId);
        ticket.setEstado("resuelto");
        ticket.setFechaResuelto(LocalDateTime.now());
        notificaciones.notificar(ticket, NotificacionServicio.TICKET_RESUELTO, "");
        return armarRespuesta("Ticket Resuelto", List.of(ticket));
    }

    public RespuestaDTO cerrar(ComandoDTO comando) {
        comando.verificarCantidad(1);
        long ticketId = comando.campo(0, "ticket_id").entero();
        Ticket ticket = tickets.buscarPorId(ticketId)
                .orElseThrow(() -> new ErrorComando("No se encontró el ticket con id " + ticketId + "."));
        if (!ticket.getSolicitante().getCorreo().equalsIgnoreCase(comando.getRemitente())) {
            throw new ErrorComando(SIN_PERMISO);
        }
        if (!ticket.getEstado().equals("resuelto")) {
            throw new ErrorComando("Solo se puede cerrar un ticket resuelto.");
        }

        tickets.cerrar(ticketId);
        ticket.setEstado("cerrado");
        notificaciones.notificar(ticket, NotificacionServicio.TICKET_CERRADO, "");
        return armarRespuesta("Ticket Cerrado", List.of(ticket));
    }

    private static RespuestaDTO armarRespuesta(String titulo, List<Ticket> tickets) {
        List<String[]> filas = new ArrayList<>();
        filas.add(ENCABEZADO);
        for (Ticket ticket : tickets) {
            filas.add(new String[] {
                    String.valueOf(ticket.getId()),
                    ticket.getAsunto(),
                    ticket.getEstado(),
                    String.valueOf(ticket.getConversacion().getId()),
                    ticket.getCategoria() == null ? "" : ticket.getCategoria().getNombre(),
                    ticket.getFechaResuelto() == null ? "" : ticket.getFechaResuelto().format(FORMATO_FECHA)
            });
        }
        return new RespuestaDTO(titulo, filas.toArray(new String[0][]), null);
    }
}
