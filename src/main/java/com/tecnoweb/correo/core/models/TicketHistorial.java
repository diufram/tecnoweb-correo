package com.tecnoweb.correo.core.models;

import com.tecnoweb.correo.core.database.Db;
import com.tecnoweb.correo.core.database.Filtros;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

public class TicketHistorial {
    private static final String COLUMNAS = "id, ticket_codigo, tipo_evento, mensaje, fecha_creacion, fecha_actualizacion";

    private Long id;
    private String ticketCodigo;
    private Ticket ticket;
    private String tipoEvento;
    private String mensaje;
    private OffsetDateTime fechaCreacion;
    private OffsetDateTime fechaActualizacion;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getTicketCodigo() {
        return ticketCodigo;
    }

    public void setTicketCodigo(String ticketCodigo) {
        this.ticketCodigo = ticketCodigo;
        this.ticket = null;
    }

    public Ticket getTicket() {
        if (ticket == null && ticketCodigo != null) {
            ticket = Ticket.buscarPorCodigo(ticketCodigo).orElse(null);
        }
        return ticket;
    }

    public void setTicket(Ticket ticket) {
        this.ticket = ticket;
        this.ticketCodigo = ticket == null ? null : ticket.getCodigo();
    }

    public String getTipoEvento() {
        return tipoEvento;
    }

    public void setTipoEvento(String tipoEvento) {
        this.tipoEvento = tipoEvento;
    }

    public String getMensaje() {
        return mensaje;
    }

    public void setMensaje(String mensaje) {
        this.mensaje = mensaje;
    }

    public OffsetDateTime getFechaCreacion() {
        return fechaCreacion;
    }

    public void setFechaCreacion(OffsetDateTime fechaCreacion) {
        this.fechaCreacion = fechaCreacion;
    }

    public OffsetDateTime getFechaActualizacion() {
        return fechaActualizacion;
    }

    public void setFechaActualizacion(OffsetDateTime fechaActualizacion) {
        this.fechaActualizacion = fechaActualizacion;
    }

    public static Optional<TicketHistorial> buscarPorId(Long id) {
        return Db.consultarUno("SELECT " + COLUMNAS + " FROM ticket_historial WHERE id = ?", TicketHistorial::desde, id);
    }

    public static List<TicketHistorial> listarPorTicket(String ticketCodigo) {
        return Db.consultar("SELECT " + COLUMNAS + " FROM ticket_historial WHERE ticket_codigo = ? ORDER BY fecha_creacion, id",
                TicketHistorial::desde, ticketCodigo);
    }

    /** Con {@code tipoEvento} nulo salen todos los eventos del ticket. */
    public static List<TicketHistorial> listarPorTicket(String ticketCodigo, String tipoEvento) {
        Filtros filtros = new Filtros().agregar("ticket_codigo = ?", ticketCodigo)
                .siHay(tipoEvento, "tipo_evento = ?", tipoEvento);
        return Db.consultar("SELECT " + COLUMNAS + " FROM ticket_historial" + filtros.donde()
                + " ORDER BY fecha_creacion, id", TicketHistorial::desde, filtros.parametros());
    }

    public static List<TicketHistorial> listar() {
        return Db.consultar("SELECT " + COLUMNAS + " FROM ticket_historial ORDER BY id", TicketHistorial::desde);
    }

    public TicketHistorial crear() {
        return Db.consultarUno(
                "INSERT INTO ticket_historial (ticket_codigo, tipo_evento, mensaje, fecha_creacion, fecha_actualizacion) "
                        + "VALUES (?, ?, ?, now(), now()) RETURNING " + COLUMNAS,
                TicketHistorial::desde,
                ticketCodigo,
                tipoEvento,
                mensaje)
                .orElseThrow();
    }

    public TicketHistorial actualizar() {
        return Db.consultarUno(
                "UPDATE ticket_historial SET ticket_codigo = ?, tipo_evento = ?, mensaje = ?, fecha_actualizacion = now() WHERE id = ? RETURNING " + COLUMNAS,
                TicketHistorial::desde,
                ticketCodigo,
                tipoEvento,
                mensaje,
                id)
                .orElseThrow(() -> new IllegalStateException("No existe TicketHistorial para actualizar"));
    }

    public boolean eliminar() {
        return Db.ejecutar("DELETE FROM ticket_historial WHERE id = ?", id) > 0;
    }

    private static TicketHistorial desde(ResultSet fila) throws SQLException {
        TicketHistorial ticketHistorial = new TicketHistorial();
        ticketHistorial.setId(fila.getObject("id", Long.class));
        ticketHistorial.setTicketCodigo(fila.getString("ticket_codigo"));
        ticketHistorial.setTipoEvento(fila.getString("tipo_evento"));
        ticketHistorial.setMensaje(fila.getString("mensaje"));
        ticketHistorial.setFechaCreacion(fila.getObject("fecha_creacion", OffsetDateTime.class));
        ticketHistorial.setFechaActualizacion(fila.getObject("fecha_actualizacion", OffsetDateTime.class));
        return ticketHistorial;
    }
}
