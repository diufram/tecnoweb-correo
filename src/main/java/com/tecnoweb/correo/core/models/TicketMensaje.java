package com.tecnoweb.correo.core.models;

import com.tecnoweb.correo.core.database.Db;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

public class TicketMensaje {
    private static final String COLUMNAS = "id, ticket_codigo, usuario_ci, tipo_emisor, canal_origen, remitente_correo, remitente_nombre, cuerpo_mensaje, fecha_creacion";

    private Long id;
    private String ticketCodigo;
    private Ticket ticket;
    private String usuarioCi;
    private Usuario usuario;
    private String tipoEmisor;
    private String canalOrigen;
    private String remitenteCorreo;
    private String remitenteNombre;
    private String cuerpoMensaje;
    private OffsetDateTime fechaCreacion;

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

    public String getUsuarioCi() {
        return usuarioCi;
    }

    public void setUsuarioCi(String usuarioCi) {
        this.usuarioCi = usuarioCi;
        this.usuario = null;
    }

    public Usuario getUsuario() {
        if (usuario == null && usuarioCi != null) {
            usuario = Usuario.buscarPorCi(usuarioCi).orElse(null);
        }
        return usuario;
    }

    public void setUsuario(Usuario usuario) {
        this.usuario = usuario;
        this.usuarioCi = usuario == null ? null : usuario.getCi();
    }

    public String getTipoEmisor() {
        return tipoEmisor;
    }

    public void setTipoEmisor(String tipoEmisor) {
        this.tipoEmisor = tipoEmisor;
    }

    public String getCanalOrigen() {
        return canalOrigen;
    }

    public void setCanalOrigen(String canalOrigen) {
        this.canalOrigen = canalOrigen;
    }

    public String getRemitenteCorreo() {
        return remitenteCorreo;
    }

    public void setRemitenteCorreo(String remitenteCorreo) {
        this.remitenteCorreo = remitenteCorreo;
    }

    public String getRemitenteNombre() {
        return remitenteNombre;
    }

    public void setRemitenteNombre(String remitenteNombre) {
        this.remitenteNombre = remitenteNombre;
    }

    public String getCuerpoMensaje() {
        return cuerpoMensaje;
    }

    public void setCuerpoMensaje(String cuerpoMensaje) {
        this.cuerpoMensaje = cuerpoMensaje;
    }

    public OffsetDateTime getFechaCreacion() {
        return fechaCreacion;
    }

    public void setFechaCreacion(OffsetDateTime fechaCreacion) {
        this.fechaCreacion = fechaCreacion;
    }

    public static Optional<TicketMensaje> buscarPorId(Long id) {
        return Db.consultarUno("SELECT " + COLUMNAS + " FROM ticket_mensaje WHERE id = ?", TicketMensaje::desde, id);
    }

    public static List<TicketMensaje> listarPorTicket(String ticketCodigo) {
        return Db.consultar("SELECT " + COLUMNAS + " FROM ticket_mensaje WHERE ticket_codigo = ? ORDER BY fecha_creacion, id",
                TicketMensaje::desde, ticketCodigo);
    }

    public static List<TicketMensaje> listar() {
        return Db.consultar("SELECT " + COLUMNAS + " FROM ticket_mensaje ORDER BY id", TicketMensaje::desde);
    }

    public TicketMensaje crear() {
        return Db.consultarUno(
                "INSERT INTO ticket_mensaje (ticket_codigo, usuario_ci, tipo_emisor, canal_origen, remitente_correo, remitente_nombre, cuerpo_mensaje, fecha_creacion) "
                        + "VALUES (?, ?, ?, ?, ?, ?, ?, now()) RETURNING " + COLUMNAS,
                TicketMensaje::desde,
                ticketCodigo,
                usuarioCi,
                tipoEmisor,
                canalOrigen,
                remitenteCorreo,
                remitenteNombre,
                cuerpoMensaje)
                .orElseThrow();
    }

    public TicketMensaje actualizar() {
        return Db.consultarUno(
                "UPDATE ticket_mensaje SET ticket_codigo = ?, usuario_ci = ?, tipo_emisor = ?, canal_origen = ?, remitente_correo = ?, remitente_nombre = ?, cuerpo_mensaje = ? WHERE id = ? RETURNING " + COLUMNAS,
                TicketMensaje::desde,
                ticketCodigo,
                usuarioCi,
                tipoEmisor,
                canalOrigen,
                remitenteCorreo,
                remitenteNombre,
                cuerpoMensaje,
                id)
                .orElseThrow(() -> new IllegalStateException("No existe TicketMensaje para actualizar"));
    }

    public boolean eliminar() {
        return Db.ejecutar("DELETE FROM ticket_mensaje WHERE id = ?", id) > 0;
    }

    private static TicketMensaje desde(ResultSet fila) throws SQLException {
        TicketMensaje ticketMensaje = new TicketMensaje();
        ticketMensaje.setId(fila.getObject("id", Long.class));
        ticketMensaje.setTicketCodigo(fila.getString("ticket_codigo"));
        ticketMensaje.setUsuarioCi(fila.getString("usuario_ci"));
        ticketMensaje.setTipoEmisor(fila.getString("tipo_emisor"));
        ticketMensaje.setCanalOrigen(fila.getString("canal_origen"));
        ticketMensaje.setRemitenteCorreo(fila.getString("remitente_correo"));
        ticketMensaje.setRemitenteNombre(fila.getString("remitente_nombre"));
        ticketMensaje.setCuerpoMensaje(fila.getString("cuerpo_mensaje"));
        ticketMensaje.setFechaCreacion(fila.getObject("fecha_creacion", OffsetDateTime.class));
        return ticketMensaje;
    }
}
