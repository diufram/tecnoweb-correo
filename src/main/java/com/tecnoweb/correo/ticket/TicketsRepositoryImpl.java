package com.tecnoweb.correo.ticket;

import com.tecnoweb.correo.client.ClientDB;
import com.tecnoweb.correo.help.MyException;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class TicketsRepositoryImpl implements TicketsRepository {

    private ClientDB db;

    public TicketsRepositoryImpl() {
        this.db = new ClientDB();
    }

    @Override
    public List<TicketsDTO> getAllTickets() {
        Connection conn = null;
        List<TicketsDTO> tickets = new ArrayList<>();

        try {
            conn = db.establecerConexion();
            String sql = "SELECT * FROM tickets";
            PreparedStatement stmt = conn.prepareStatement(sql);

            ResultSet rs = stmt.executeQuery();
            while (rs.next()) {
                TicketsDTO ticket = new TicketsDTO();
                ticket.setId(rs.getString("id"));
                ticket.setNro(rs.getString("nro"));
                ticket.setDetalles(rs.getString("detalles"));
                ticket.setEstado(rs.getString("estado"));
                ticket.setReservaId(rs.getString("reserva_id"));
                tickets.add(ticket);
            }
        } catch (SQLException e) {
            throw new MyException("Error al obtener tickets de la base de datos", e.getErrorCode());
        } finally {
            if (conn != null) {
                db.cerrarConexion();
            }
        }

        return tickets;
    }

    @Override
    public TicketsDTO findTicket(String id) {
        Connection conn = null;
        TicketsDTO ticket = null;

        try {
            conn = db.establecerConexion();
            String sql = "SELECT * FROM tickets WHERE id = ?";
            PreparedStatement stmt = conn.prepareStatement(sql);
            stmt.setInt(1, Integer.parseInt(id));

            ResultSet rs = stmt.executeQuery();
            if (rs.next()) {
                ticket = new TicketsDTO();
                ticket.setId(rs.getString("id"));
                ticket.setNro(rs.getString("nro"));
                ticket.setDetalles(rs.getString("detalles"));
                ticket.setEstado(rs.getString("estado"));
                ticket.setReservaId(rs.getString("reserva_id"));
            } else {
                throw new MyException("Ticket no encontrado con ID: " + id, 0);
            }
        } catch (SQLException e) {
            throw new MyException("Error al buscar el ticket: " + e.getMessage(), e.getErrorCode());
        } finally {
            if (conn != null) {
                db.cerrarConexion();
            }
        }

        return ticket;
    }

    @Override
    public TicketsDTO createTicket(String nro, String detalles, String estado, String reserva_id) {
        Connection conn = null;

        try {
            conn = db.establecerConexion();
            String sql = "INSERT INTO tickets (detalles, nro, estado, reserva_id) VALUES (?, ?, ?, ?)";
            PreparedStatement stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
            stmt.setString(1, detalles);
            stmt.setInt(2, Integer.parseInt(nro));
            stmt.setString(3, estado);
            stmt.setLong(4, Long.parseLong(reserva_id));

            int rowsAffected = stmt.executeUpdate();
            if (rowsAffected == 0) {
                throw new MyException("No se pudo crear el ticket", 0);
            }

            ResultSet rs = stmt.getGeneratedKeys();
            if (rs.next()) {
                String id = rs.getString(1);
                return findTicket(id);
            } else {
                throw new MyException("No se pudo obtener el ID del nuevo ticket", 0);
            }
        } catch (SQLException e) {
            throw new MyException("Error al crear el ticket: " + e.getMessage(), e.getErrorCode());
        } finally {
            if (conn != null) {
                db.cerrarConexion();
            }
        }
    }

    @Override
    public TicketsDTO updateTicket(TicketsDTO ticket) {
        Connection conn = null;

        try {
            conn = db.establecerConexion();
            String sql = "UPDATE tickets SET  detalles = ?, nro = ?, estado = ?, reserva_id = ? WHERE id = ?";
            PreparedStatement stmt = conn.prepareStatement(sql);

            stmt.setString(1, ticket.getDetalles());
            stmt.setInt(2, Integer.parseInt(ticket.getNro()));
            stmt.setString(3, ticket.getEstado());
            stmt.setLong(4, Integer.parseInt(ticket.getReservaId()));
            stmt.setInt(5, Integer.parseInt(ticket.getId()));

            int rowsAffected = stmt.executeUpdate();
            if (rowsAffected > 0) {
                return findTicket(ticket.getId());
            } else {
                throw new MyException("Ticket no encontrado con ID: " + ticket.getId(), 0);
            }
        } catch (SQLException e) {
            throw new MyException("Error al actualizar el ticket: " + e.getMessage(), e.getErrorCode());
        } finally {
            if (conn != null) {
                db.cerrarConexion();
            }
        }
    }

    @Override
    public boolean deleteTicketById(String id) {
        Connection conn = null;

        try {
            conn = db.establecerConexion();
            String sql = "DELETE FROM tickets WHERE id = ?";
            PreparedStatement stmt = conn.prepareStatement(sql);
            stmt.setInt(1, Integer.parseInt(id));

            int rowsAffected = stmt.executeUpdate();
            return rowsAffected > 0;
        } catch (SQLException e) {
            throw new MyException("Error al eliminar el ticket: " + e.getMessage(), e.getErrorCode());
        } finally {
            if (conn != null) {
                db.cerrarConexion();
            }
        }
    }

    @Override
    public List<String[]> getAtrTickets(String[] atributos, String atrs) {
        Connection conn = null;
        List<String[]> resultList = new ArrayList<>();

        try {
            conn = db.establecerConexion();
            String sql = "SELECT " + atrs + " FROM tickets";
            PreparedStatement stmt = conn.prepareStatement(sql);

            ResultSet rs = stmt.executeQuery();
            while (rs.next()) {
                String[] fila = new String[atributos.length];
                for (int i = 0; i < atributos.length; i++) {
                    fila[i] = rs.getString(atributos[i]);
                }
                resultList.add(fila);
            }
        } catch (SQLException e) {
            System.err.println("Error al obtener atributos de tickets: " + e.getMessage());
        } finally {
            if (conn != null) {
                db.cerrarConexion();
            }
        }

        return resultList;
    }
}
