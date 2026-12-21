package com.tecnoweb.correo.core.models;

import com.tecnoweb.correo.core.database.Db;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
import java.util.Optional;

public class TicketCategoria {
    private static final String COLUMNAS = "ticket_codigo, categoria_id";

    private String ticketCodigo;
    private Ticket ticket;
    private Long categoriaId;
    private Categoria categoria;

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

    public Long getCategoriaId() {
        return categoriaId;
    }

    public void setCategoriaId(Long categoriaId) {
        this.categoriaId = categoriaId;
        this.categoria = null;
    }

    public Categoria getCategoria() {
        if (categoria == null && categoriaId != null) {
            categoria = Categoria.buscarPorId(categoriaId).orElse(null);
        }
        return categoria;
    }

    public void setCategoria(Categoria categoria) {
        this.categoria = categoria;
        this.categoriaId = categoria == null ? null : categoria.getId();
    }

    public static Optional<TicketCategoria> buscarPorId(String ticketCodigo, Long categoriaId) {
        return Db.consultarUno("SELECT " + COLUMNAS + " FROM ticket_categoria WHERE ticket_codigo = ? AND categoria_id = ?", TicketCategoria::desde, ticketCodigo, categoriaId);
    }

    public static List<TicketCategoria> listarPorTicket(String ticketCodigo) {
        return Db.consultar("SELECT " + COLUMNAS + " FROM ticket_categoria WHERE ticket_codigo = ? ORDER BY categoria_id",
                TicketCategoria::desde, ticketCodigo);
    }

    public static List<TicketCategoria> listar() {
        return Db.consultar("SELECT " + COLUMNAS + " FROM ticket_categoria ORDER BY ticket_codigo, categoria_id", TicketCategoria::desde);
    }

    public TicketCategoria crear() {
        return Db.consultarUno(
                "INSERT INTO ticket_categoria (ticket_codigo, categoria_id) "
                        + "VALUES (?, ?) RETURNING " + COLUMNAS,
                TicketCategoria::desde,
                ticketCodigo,
                categoriaId)
                .orElseThrow();
    }

    public boolean eliminar() {
        return Db.ejecutar("DELETE FROM ticket_categoria WHERE ticket_codigo = ? AND categoria_id = ?", ticketCodigo, categoriaId) > 0;
    }

    private static TicketCategoria desde(ResultSet fila) throws SQLException {
        TicketCategoria ticketCategoria = new TicketCategoria();
        ticketCategoria.setTicketCodigo(fila.getString("ticket_codigo"));
        ticketCategoria.setCategoriaId(fila.getObject("categoria_id", Long.class));
        return ticketCategoria;
    }
}
