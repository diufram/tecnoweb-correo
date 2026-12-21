package com.tecnoweb.correo.core.models;

import com.tecnoweb.correo.core.database.Db;
import com.tecnoweb.correo.core.database.Filtros;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

public class Asignacion {
    private static final String COLUMNAS = "id, ticket_codigo, estado, tipo_origen, motivo_solicitud, motivo_resolucion, fecha_creacion, fecha_actualizacion";

    private Long id;
    private String ticketCodigo;
    private Ticket ticket;
    private String estado;
    private String tipoOrigen;
    private String motivoSolicitud;
    private String motivoResolucion;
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

    public String getEstado() {
        return estado;
    }

    public void setEstado(String estado) {
        this.estado = estado;
    }

    public String getTipoOrigen() {
        return tipoOrigen;
    }

    public void setTipoOrigen(String tipoOrigen) {
        this.tipoOrigen = tipoOrigen;
    }

    public String getMotivoSolicitud() {
        return motivoSolicitud;
    }

    public void setMotivoSolicitud(String motivoSolicitud) {
        this.motivoSolicitud = motivoSolicitud;
    }

    public String getMotivoResolucion() {
        return motivoResolucion;
    }

    public void setMotivoResolucion(String motivoResolucion) {
        this.motivoResolucion = motivoResolucion;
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

    public static Optional<Asignacion> buscarPorId(Long id) {
        return Db.consultarUno("SELECT " + COLUMNAS + " FROM asignacion WHERE id = ?", Asignacion::desde, id);
    }

    public static Optional<Asignacion> buscarPendienteDeTicket(String ticketCodigo) {
        return Db.consultarUno("SELECT " + COLUMNAS + " FROM asignacion WHERE ticket_codigo = ? AND estado = 'PENDIENTE'",
                Asignacion::desde, ticketCodigo);
    }

    /** Si {@code participanteCi} no es nulo, solo los trámites en los que participa ese usuario. */
    public static List<Asignacion> listarFiltrado(String ticketCodigo, String estado, String tipoOrigen,
            String participanteCi, int limite, int desplazamiento) {
        Filtros filtros = filtros(ticketCodigo, estado, tipoOrigen, participanteCi);
        return Db.consultar("SELECT " + COLUMNAS + " FROM asignacion" + filtros.donde()
                + " ORDER BY fecha_creacion DESC, id DESC LIMIT ? OFFSET ?", Asignacion::desde,
                filtros.parametrosCon(limite, desplazamiento));
    }

    /** Solicitudes de reasignación por resolver: primero las de prioridad más urgente y luego las más antiguas. */
    public static List<Asignacion> listarPendientes(int limite, int desplazamiento) {
        return Db.consultar("SELECT " + COLUMNAS + " FROM asignacion WHERE estado = 'PENDIENTE' "
                + "ORDER BY (SELECT p.peso_nivel FROM ticket t JOIN prioridad p ON p.codigo = t.prioridad_codigo "
                + "WHERE t.codigo = asignacion.ticket_codigo), fecha_creacion, id LIMIT ? OFFSET ?",
                Asignacion::desde, limite, desplazamiento);
    }

    public static long contarFiltrado(String ticketCodigo, String estado, String tipoOrigen, String participanteCi) {
        Filtros filtros = filtros(ticketCodigo, estado, tipoOrigen, participanteCi);
        return Db.consultarUno("SELECT count(*) FROM asignacion" + filtros.donde(), fila -> fila.getLong(1),
                filtros.parametros()).orElse(0L);
    }

    private static Filtros filtros(String ticketCodigo, String estado, String tipoOrigen, String participanteCi) {
        return new Filtros()
                .siHay(ticketCodigo, "ticket_codigo = ?", ticketCodigo)
                .siHay(estado, "estado = ?", estado)
                .siHay(tipoOrigen, "tipo_origen = ?", tipoOrigen)
                .siHay(participanteCi, "id IN (SELECT asignacion_id FROM usuario_asignacion WHERE usuario_ci = ?)",
                        participanteCi);
    }

    public static List<Asignacion> listar() {
        return Db.consultar("SELECT " + COLUMNAS + " FROM asignacion ORDER BY id", Asignacion::desde);
    }

    public Asignacion crear() {
        return Db.consultarUno(
                "INSERT INTO asignacion (ticket_codigo, estado, tipo_origen, motivo_solicitud, motivo_resolucion, fecha_creacion, fecha_actualizacion) "
                        + "VALUES (?, ?, ?, ?, ?, now(), now()) RETURNING " + COLUMNAS,
                Asignacion::desde,
                ticketCodigo,
                estado,
                tipoOrigen,
                motivoSolicitud,
                motivoResolucion)
                .orElseThrow();
    }

    public Asignacion actualizar() {
        return Db.consultarUno(
                "UPDATE asignacion SET ticket_codigo = ?, estado = ?, tipo_origen = ?, motivo_solicitud = ?, motivo_resolucion = ?, fecha_actualizacion = now() WHERE id = ? RETURNING " + COLUMNAS,
                Asignacion::desde,
                ticketCodigo,
                estado,
                tipoOrigen,
                motivoSolicitud,
                motivoResolucion,
                id)
                .orElseThrow(() -> new IllegalStateException("No existe Asignacion para actualizar"));
    }

    public boolean eliminar() {
        return Db.ejecutar("DELETE FROM asignacion WHERE id = ?", id) > 0;
    }

    private static Asignacion desde(ResultSet fila) throws SQLException {
        Asignacion asignacion = new Asignacion();
        asignacion.setId(fila.getObject("id", Long.class));
        asignacion.setTicketCodigo(fila.getString("ticket_codigo"));
        asignacion.setEstado(fila.getString("estado"));
        asignacion.setTipoOrigen(fila.getString("tipo_origen"));
        asignacion.setMotivoSolicitud(fila.getString("motivo_solicitud"));
        asignacion.setMotivoResolucion(fila.getString("motivo_resolucion"));
        asignacion.setFechaCreacion(fila.getObject("fecha_creacion", OffsetDateTime.class));
        asignacion.setFechaActualizacion(fila.getObject("fecha_actualizacion", OffsetDateTime.class));
        return asignacion;
    }
}
