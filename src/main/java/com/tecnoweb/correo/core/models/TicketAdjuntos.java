package com.tecnoweb.correo.core.models;

import com.tecnoweb.correo.core.database.Db;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

public class TicketAdjuntos {
    private static final String COLUMNAS = "id, ticket_mensaje_id, nombre_original, extension, nombre_almacenado, ruta_almacenado, fecha_creacion";

    private Long id;
    private Long ticketMensajeId;
    private TicketMensaje ticketMensaje;
    private String nombreOriginal;
    private String extension;
    private String nombreAlmacenado;
    private String rutaAlmacenado;
    private OffsetDateTime fechaCreacion;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getTicketMensajeId() {
        return ticketMensajeId;
    }

    public void setTicketMensajeId(Long ticketMensajeId) {
        this.ticketMensajeId = ticketMensajeId;
        this.ticketMensaje = null;
    }

    public TicketMensaje getTicketMensaje() {
        if (ticketMensaje == null && ticketMensajeId != null) {
            ticketMensaje = TicketMensaje.buscarPorId(ticketMensajeId).orElse(null);
        }
        return ticketMensaje;
    }

    public void setTicketMensaje(TicketMensaje ticketMensaje) {
        this.ticketMensaje = ticketMensaje;
        this.ticketMensajeId = ticketMensaje == null ? null : ticketMensaje.getId();
    }

    public String getNombreOriginal() {
        return nombreOriginal;
    }

    public void setNombreOriginal(String nombreOriginal) {
        this.nombreOriginal = nombreOriginal;
    }

    public String getExtension() {
        return extension;
    }

    public void setExtension(String extension) {
        this.extension = extension;
    }

    public String getNombreAlmacenado() {
        return nombreAlmacenado;
    }

    public void setNombreAlmacenado(String nombreAlmacenado) {
        this.nombreAlmacenado = nombreAlmacenado;
    }

    public String getRutaAlmacenado() {
        return rutaAlmacenado;
    }

    public void setRutaAlmacenado(String rutaAlmacenado) {
        this.rutaAlmacenado = rutaAlmacenado;
    }

    public OffsetDateTime getFechaCreacion() {
        return fechaCreacion;
    }

    public void setFechaCreacion(OffsetDateTime fechaCreacion) {
        this.fechaCreacion = fechaCreacion;
    }

    public static Optional<TicketAdjuntos> buscarPorId(Long id) {
        return Db.consultarUno("SELECT " + COLUMNAS + " FROM ticket_adjuntos WHERE id = ?", TicketAdjuntos::desde, id);
    }

    public static List<TicketAdjuntos> listarPorTicket(String ticketCodigo) {
        return Db.consultar("SELECT " + COLUMNAS + " FROM ticket_adjuntos WHERE ticket_mensaje_id IN "
                + "(SELECT id FROM ticket_mensaje WHERE ticket_codigo = ?) ORDER BY id", TicketAdjuntos::desde,
                ticketCodigo);
    }

    public static List<TicketAdjuntos> listar() {
        return Db.consultar("SELECT " + COLUMNAS + " FROM ticket_adjuntos ORDER BY id", TicketAdjuntos::desde);
    }

    public TicketAdjuntos crear() {
        return Db.consultarUno(
                "INSERT INTO ticket_adjuntos (ticket_mensaje_id, nombre_original, extension, nombre_almacenado, ruta_almacenado, fecha_creacion) "
                        + "VALUES (?, ?, ?, ?, ?, now()) RETURNING " + COLUMNAS,
                TicketAdjuntos::desde,
                ticketMensajeId,
                nombreOriginal,
                extension,
                nombreAlmacenado,
                rutaAlmacenado)
                .orElseThrow();
    }

    public TicketAdjuntos actualizar() {
        return Db.consultarUno(
                "UPDATE ticket_adjuntos SET ticket_mensaje_id = ?, nombre_original = ?, extension = ?, nombre_almacenado = ?, ruta_almacenado = ? WHERE id = ? RETURNING " + COLUMNAS,
                TicketAdjuntos::desde,
                ticketMensajeId,
                nombreOriginal,
                extension,
                nombreAlmacenado,
                rutaAlmacenado,
                id)
                .orElseThrow(() -> new IllegalStateException("No existe TicketAdjuntos para actualizar"));
    }

    public boolean eliminar() {
        return Db.ejecutar("DELETE FROM ticket_adjuntos WHERE id = ?", id) > 0;
    }

    private static TicketAdjuntos desde(ResultSet fila) throws SQLException {
        TicketAdjuntos ticketAdjuntos = new TicketAdjuntos();
        ticketAdjuntos.setId(fila.getObject("id", Long.class));
        ticketAdjuntos.setTicketMensajeId(fila.getObject("ticket_mensaje_id", Long.class));
        ticketAdjuntos.setNombreOriginal(fila.getString("nombre_original"));
        ticketAdjuntos.setExtension(fila.getString("extension"));
        ticketAdjuntos.setNombreAlmacenado(fila.getString("nombre_almacenado"));
        ticketAdjuntos.setRutaAlmacenado(fila.getString("ruta_almacenado"));
        ticketAdjuntos.setFechaCreacion(fila.getObject("fecha_creacion", OffsetDateTime.class));
        return ticketAdjuntos;
    }
}
