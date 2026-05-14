
package com.tecnoweb.correo.reserva_servicios;

import com.tecnoweb.correo.client.ClientDB;
import com.tecnoweb.correo.help.MyException;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class ReservaServicioRepositoryImpl implements ReservaServicioRepository {

    private ClientDB db;

    public ReservaServicioRepositoryImpl() {
        this.db = new ClientDB();
    }

    @Override
    public List<ReservaServicioDTO> getAllReservaServicios() {
        Connection conn = null;
        List<ReservaServicioDTO> lista = new ArrayList<>();

        try {
            conn = db.establecerConexion();
            String sql = "SELECT * FROM reserva_servicios";
            PreparedStatement stmt = conn.prepareStatement(sql);

            ResultSet rs = stmt.executeQuery();
            while (rs.next()) {
                ReservaServicioDTO reservaServicio = new ReservaServicioDTO();
                reservaServicio.setId(rs.getString("id"));
                reservaServicio.setReserva_id(rs.getString("reserva_id"));
                reservaServicio.setServicio_id(rs.getString("servicio_id"));
                lista.add(reservaServicio);
            }
        } catch (SQLException e) {
            throw new MyException("Error al obtener los registros de reserva_servicio", e.getErrorCode());
        } finally {
            if (conn != null) db.cerrarConexion();
        }

        return lista;
    }

    @Override
    public ReservaServicioDTO findReservaServicio(String id) {
        Connection conn = null;
        ReservaServicioDTO reservaServicio = null;

        try {
            conn = db.establecerConexion();
            String sql = "SELECT * FROM reserva_servicios WHERE id = ?";
            PreparedStatement stmt = conn.prepareStatement(sql);
            stmt.setLong(1, Long.parseLong(id));

            ResultSet rs = stmt.executeQuery();
            if (rs.next()) {
                reservaServicio = new ReservaServicioDTO();
                reservaServicio.setId(rs.getString("id"));
                reservaServicio.setReserva_id(rs.getString("reserva_id"));
                reservaServicio.setServicio_id(rs.getString("servicio_id"));
            } else {
                throw new MyException("No se encontró el registro con ID: " + id, 0);
            }
        } catch (SQLException e) {
            throw new MyException("Error al buscar el registro de reserva_servicio: " + e.getMessage(), e.getErrorCode());
        } finally {
            if (conn != null) db.cerrarConexion();
        }

        return reservaServicio;
    }

    @Override
    public ReservaServicioDTO createReservaServicio(String reserva_id, String servicio_id) {
        Connection conn = null;

        try {
            conn = db.establecerConexion();
            String sql = "INSERT INTO reserva_servicios (reserva_id, servicio_id) VALUES (?, ?)";
            PreparedStatement stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
            stmt.setLong(1, Integer.parseInt(reserva_id));
            stmt.setLong(2, Integer.parseInt(servicio_id));

            int rowsAffected = stmt.executeUpdate();
            if (rowsAffected == 0) {
                throw new MyException("No se pudo crear el registro en reserva_servicio", 0);
            }

            ResultSet rs = stmt.getGeneratedKeys();
            if (rs.next()) {
                String id = rs.getString(1);
                return findReservaServicio(id);
            } else {
                throw new MyException("No se pudo obtener el ID del nuevo registro", 0);
            }
        } catch (SQLException e) {
            throw new MyException("Error al crear el registro: " + e.getMessage(), e.getErrorCode());
        } finally {
            if (conn != null) db.cerrarConexion();
        }
    }

    @Override
    public ReservaServicioDTO updateReservaServicio(ReservaServicioDTO reservaServicio) {
        Connection conn = null;

        try {
            conn = db.establecerConexion();
            String sql = "UPDATE reserva_servicios SET reserva_id = ?, servicio_id = ? WHERE id = ?";
            PreparedStatement stmt = conn.prepareStatement(sql);
            stmt.setLong(1, Integer.parseInt(reservaServicio.getReserva_id()));
            stmt.setLong(2, Integer.parseInt(reservaServicio.getServicio_id()));
            stmt.setInt(3, Integer.parseInt(reservaServicio.getId()));

            int rowsAffected = stmt.executeUpdate();
            if (rowsAffected > 0) {
                return findReservaServicio(reservaServicio.getId());
            } else {
                throw new MyException("No se encontró el registro con ID: " + reservaServicio.getId(), 0);
            }
        } catch (SQLException e) {
            throw new MyException("Error al actualizar el registro: " + e.getMessage(), e.getErrorCode());
        } finally {
            if (conn != null) db.cerrarConexion();
        }
    }

    @Override
    public boolean deleteReservaServicioById(String id) {
        Connection conn = null;

        try {
            conn = db.establecerConexion();
            String sql = "DELETE FROM reserva_servicios WHERE id = ?";
            PreparedStatement stmt = conn.prepareStatement(sql);
            stmt.setString(1, id);

            int rowsAffected = stmt.executeUpdate();
            return rowsAffected > 0;
        } catch (SQLException e) {
            throw new MyException("Error al eliminar el registro: " + e.getMessage(), e.getErrorCode());
        } finally {
            if (conn != null) db.cerrarConexion();
        }
    }

    @Override
    public List<String[]> getAtrReservaServicios(String[] atributos, String atrs) {
        Connection conn = null;
        List<String[]> resultList = new ArrayList<>();

        try {
            conn = db.establecerConexion();
            String sql = "SELECT " + atrs + " FROM reserva_servicio";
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
            System.err.println("Error al obtener atributos de reserva_servicio: " + e.getMessage());
        } finally {
            if (conn != null) db.cerrarConexion();
        }

        return resultList;
    }
}

