package com.tecnoweb.correo.modules.asignacion;

import com.tecnoweb.correo.core.comandos.ErrorComando;
import com.tecnoweb.correo.core.database.models.Ticket;
import com.tecnoweb.correo.core.database.models.Usuario;
import com.tecnoweb.correo.core.dto.ComandoDTO;
import com.tecnoweb.correo.core.dto.RespuestaDTO;
import com.tecnoweb.correo.modules.notificacion.NotificacionServicio;
import com.tecnoweb.correo.modules.rol.RolSistema;
import com.tecnoweb.correo.modules.ticket.TicketRepositorio;
import com.tecnoweb.correo.modules.usuario.UsuarioRepositorio;

public class AsignacionServicio {
    private static final String[] ENCABEZADO = {"Ticket", "Técnico", "Estado", "Reasignado"};

    private final TicketRepositorio tickets;
    private final UsuarioRepositorio usuarios;
    private final AsignacionRepositorio asignaciones;
    private final NotificacionServicio notificaciones;

    public AsignacionServicio(TicketRepositorio tickets, UsuarioRepositorio usuarios,
            AsignacionRepositorio asignaciones, NotificacionServicio notificaciones) {
        this.tickets = tickets;
        this.usuarios = usuarios;
        this.asignaciones = asignaciones;
        this.notificaciones = notificaciones;
    }

    public RespuestaDTO asignar(ComandoDTO comando) {
        comando.verificarCantidad(2);
        long ticketId = comando.campo(0, "ticket_id").entero();
        long tecnicoId = comando.campo(1, "tecnico_id").entero();
        Ticket ticket = tickets.buscarPorId(ticketId)
                .orElseThrow(() -> new ErrorComando("No se encontró el ticket con id " + ticketId + "."));
        Usuario tecnico = usuarios.buscarPorId(tecnicoId)
                .filter(usuario -> usuario.getRol().getNombre().equals(RolSistema.TECNICO.name()))
                .orElseThrow(() -> new ErrorComando("El usuario " + tecnicoId + " no es un técnico."));
        if (ticket.getEstado().equals("resuelto") || ticket.getEstado().equals("cerrado")) {
            throw new ErrorComando("El ticket está " + ticket.getEstado() + " y no admite cambios.");
        }
        if (asignaciones.esTecnicoAsignado(ticketId, tecnico.getCorreo())) {
            throw new ErrorComando("El ticket ya está asignado a ese técnico.");
        }

        boolean reasignado = asignaciones.asignar(ticketId, tecnicoId);
        if (ticket.getEstado().equals("nuevo")) {
            ticket.setEstado("asignado");
        }
        notificaciones.notificar(ticket, NotificacionServicio.TICKET_ASIGNADO, "");
        return armarRespuesta(ticket, tecnico, reasignado);
    }

    private static RespuestaDTO armarRespuesta(Ticket ticket, Usuario tecnico, boolean reasignado) {
        String[] fila = {
                String.valueOf(ticket.getId()),
                tecnico.getNombre() + " " + tecnico.getApellido(),
                ticket.getEstado(),
                reasignado ? "sí" : "no"
        };
        return new RespuestaDTO("Ticket Asignado", new String[][] {ENCABEZADO, fila}, null);
    }
}
