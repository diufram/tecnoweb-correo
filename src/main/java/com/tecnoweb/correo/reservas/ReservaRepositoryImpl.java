package com.tecnoweb.correo.reservas;

import com.tecnoweb.correo.client.ClientDB;
import com.tecnoweb.correo.help.MyException;


import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class ReservaRepositoryImpl implements ReservaRepository {

    private ClientDB db;

    public ReservaRepositoryImpl() {
        this.db = new ClientDB();
    }

    @Override
    public List<ReservaDTO> getAllReservas() {
        Connection conn = null;
        List<ReservaDTO> reservas = new ArrayList<>();

        try {
            conn = db.establecerConexion();
            String sql = "SELECT * FROM reservas";
            PreparedStatement stmt = conn.prepareStatement(sql);

            ResultSet rs = stmt.executeQuery();
            while (rs.next()) {
                ReservaDTO reserva = new ReservaDTO();
                reserva.setId(rs.getString("id"));
                reserva.setFecha(rs.getString("fecha"));
                reserva.setHora(rs.getString("hora"));
                reserva.setEstado(rs.getString("estado"));
                reserva.setClienteId(rs.getString("cliente_id"));
                reservas.add(reserva);
            }
        } catch (SQLException e) {
            throw new MyException("Error al obtener reservas de la base de datos", e.getErrorCode());
        } finally {
            if (conn != null) {
                db.cerrarConexion();
            }
        }

        return reservas;
    }

    @Override
    public ReservaDTO findReserva(String id) {
        Connection conn = null;
        ReservaDTO reserva = null;

        try {
            conn = db.establecerConexion();
            String sql = "SELECT * FROM reservas WHERE id = ?";
            PreparedStatement stmt = conn.prepareStatement(sql);
            stmt.setInt(1, Integer.parseInt(id));

            ResultSet rs = stmt.executeQuery();
            if (rs.next()) {
                reserva = new ReservaDTO();
                reserva.setId(rs.getString("id"));
                reserva.setFecha(rs.getString("fecha"));
                reserva.setHora(rs.getString("hora"));
                reserva.setEstado(rs.getString("estado"));
                reserva.setClienteId(rs.getString("cliente_id"));
            } else {
                throw new MyException("Reserva no encontrada con ID: " + id, 0);
            }
        } catch (SQLException e) {
            throw new MyException("Error al buscar la reserva: " + e.getMessage(), e.getErrorCode());
        } finally {
            if (conn != null) {
                db.cerrarConexion();
            }
        }

        return reserva;
    }

    @Override
    public ReservaDTO createReserva(String fecha, String hora, String estado, String cliente_id) {
        Connection conn = null;

        try {
            conn = db.establecerConexion();
            String sql = "INSERT INTO reservas (fecha, hora, estado, cliente_id) VALUES (?, ?, ?, ?)";
            PreparedStatement stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
            stmt.setString(1, fecha);
            stmt.setString(2, hora);
            stmt.setString(3, estado);
            stmt.setLong(4, Long.parseLong(cliente_id));

            int rowsAffected = stmt.executeUpdate();
            if (rowsAffected == 0) {
                throw new MyException("No se pudo crear la reserva", 0);
            }

            ResultSet rs = stmt.getGeneratedKeys();
            if (rs.next()) {
                String id = rs.getString(1);
                return findReserva(id);
            } else {
                throw new MyException("No se pudo obtener el ID de la nueva reserva", 0);
            }
        } catch (SQLException e) {
            throw new MyException("Error al crear la reserva: " + e.getMessage(), e.getErrorCode());
        } finally {
            if (conn != null) {
                db.cerrarConexion();
            }
        }
    }

    @Override
    public ReservaDTO updateReserva(ReservaDTO reserva) {
        Connection conn = null;

        try {
            conn = db.establecerConexion();
            String sql = "UPDATE reservas SET fecha = ?, hora = ?, estado = ?, cliente_id = ? WHERE id = ?";
            PreparedStatement stmt = conn.prepareStatement(sql);

            stmt.setString(1, reserva.getFecha());
            stmt.setString(2, reserva.getHora());
            stmt.setString(3, reserva.getEstado());
            stmt.setLong(4, Integer.parseInt(reserva.getClienteId()));
            stmt.setInt(5, Integer.parseInt(reserva.getId()));

            int rowsAffected = stmt.executeUpdate();
            if (rowsAffected > 0) {
                return findReserva(reserva.getId());
            } else {
                throw new MyException("Reserva no encontrada con ID: " + reserva.getId(), 0);
            }
        } catch (SQLException e) {
            throw new MyException("Error al actualizar la reserva: " + e.getMessage(), e.getErrorCode());
        } finally {
            if (conn != null) {
                db.cerrarConexion();
            }
        }
    }

    @Override
    public boolean deleteReservaById(String id) {
        Connection conn = null;

        try {
            conn = db.establecerConexion();
            String sql = "DELETE FROM reservas WHERE id = ?";
            PreparedStatement stmt = conn.prepareStatement(sql);
            stmt.setInt(1, Integer.parseInt(id));

            int rowsAffected = stmt.executeUpdate();
            return rowsAffected > 0;
        } catch (SQLException e) {
            throw new MyException("Error al eliminar la reserva: " + e.getMessage(), e.getErrorCode());
        } finally {
            if (conn != null) {
                db.cerrarConexion();
            }
        }
    }

    @Override
    public List<String[]> getAtrReservas(String[] atributos, String atrs) {
        Connection conn = null;
        List<String[]> resultList = new ArrayList<>();

        try {
            conn = db.establecerConexion();
            String sql = "SELECT " + atrs + " FROM reservas";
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
            System.err.println("Error al obtener atributos de reservas: " + e.getMessage());
        } finally {
            if (conn != null) {
                db.cerrarConexion();
            }
        }

        return resultList;
    }
}
