/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.tecnoweb.correo.avances;

import com.tecnoweb.correo.client.ClientDB;
import com.tecnoweb.correo.help.MyException;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class AvanceRepositoryImpl implements AvanceRepository {

    private ClientDB db;

    public AvanceRepositoryImpl() {
        this.db = new ClientDB();
    }

    @Override
    public List<AvanceDTO> getAllAvances() {
        Connection conn = null;
        List<AvanceDTO> avances = new ArrayList<>();

        try {
            conn = db.establecerConexion();
            String sql = "SELECT * FROM avances";
            PreparedStatement stmt = conn.prepareStatement(sql);

            ResultSet rs = stmt.executeQuery();
            while (rs.next()) {
                AvanceDTO avance = new AvanceDTO();
                avance.setId(rs.getString("id"));
                avance.setNotas(rs.getString("notas"));
                avance.setFoto(rs.getString("foto"));
                avance.setEstado(rs.getString("estado"));
                avance.setReservaId(rs.getString("reserva_id"));
                avances.add(avance);
            }
        } catch (SQLException e) {
            throw new MyException("Error al obtener avances de la base de datos", e.getErrorCode());
        } finally {
            if (conn != null) {
                db.cerrarConexion();
            }
        }

        return avances;
    }

    @Override
    public AvanceDTO findAvance(String id) {
        Connection conn = null;
        AvanceDTO avance = null;

        try {
            conn = db.establecerConexion();
            String sql = "SELECT * FROM avances WHERE id = ?";
            PreparedStatement stmt = conn.prepareStatement(sql);
            stmt.setInt(1, Integer.parseInt(id));

            ResultSet rs = stmt.executeQuery();
            if (rs.next()) {
                avance = new AvanceDTO();
                avance.setId(rs.getString("id"));
                avance.setNotas(rs.getString("notas"));
                avance.setFoto(rs.getString("foto"));
                avance.setEstado(rs.getString("estado"));
                avance.setReservaId(rs.getString("reserva_id"));
            } else {
                throw new MyException("Avance no encontrado con ID: " + id, 0);
            }
        } catch (SQLException e) {
            throw new MyException("Error al buscar el avance: " + e.getMessage(), e.getErrorCode());
        } finally {
            if (conn != null) {
                db.cerrarConexion();
            }
        }

        return avance;
    }

    @Override
    public AvanceDTO createAvance(String notas, String foto, String estado, String reserva_id) {
        Connection conn = null;

        try {
            conn = db.establecerConexion();
            String sql = "INSERT INTO avances (notas, foto, estado, reserva_id) VALUES (?, ?, ?, ?)";
            PreparedStatement stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
            stmt.setString(1, notas);
            stmt.setString(2, foto);
            stmt.setString(3, estado);
            stmt.setLong(4, Integer.parseInt(reserva_id));

            int rowsAffected = stmt.executeUpdate();
            if (rowsAffected == 0) {
                throw new MyException("No se pudo crear el avance", 0);
            }

            ResultSet rs = stmt.getGeneratedKeys();
            if (rs.next()) {
                String id = rs.getString(1);
                return findAvance(id);
            } else {
                throw new MyException("No se pudo obtener el ID del nuevo avance", 0);
            }
        } catch (SQLException e) {
            throw new MyException("Error al crear el avance: " + e.getMessage(), e.getErrorCode());
        } finally {
            if (conn != null) {
                db.cerrarConexion();
            }
        }
    }

    @Override
    public AvanceDTO updateAvance(AvanceDTO avance) {
        Connection conn = null;

        try {
            conn = db.establecerConexion();
            String sql = "UPDATE avances SET notas = ?, foto = ?, estado = ?, reserva_id = ? WHERE id = ?";
            PreparedStatement stmt = conn.prepareStatement(sql);

            stmt.setString(1, avance.getNotas());
            stmt.setString(2, avance.getFoto());
            stmt.setString(3, avance.getEstado());
            stmt.setLong(4, Integer.parseInt(avance.getReservaId()));
            stmt.setInt(5, Integer.parseInt(avance.getId()));

            int rowsAffected = stmt.executeUpdate();
            if (rowsAffected > 0) {
                return findAvance(avance.getId());
            } else {
                throw new MyException("Avance no encontrado con ID: " + avance.getId(), 0);
            }
        } catch (SQLException e) {
            throw new MyException("Error al actualizar el avance: " + e.getMessage(), e.getErrorCode());
        } finally {
            if (conn != null) {
                db.cerrarConexion();
            }
        }
    }

    @Override
    public boolean deleteAvanceById(String id) {
        Connection conn = null;

        try {
            conn = db.establecerConexion();
            String sql = "DELETE FROM avances WHERE id = ?";
            PreparedStatement stmt = conn.prepareStatement(sql);
            stmt.setInt(1, Integer.parseInt(id));

            int rowsAffected = stmt.executeUpdate();
            return rowsAffected > 0;
        } catch (SQLException e) {
            throw new MyException("Error al eliminar el avance: " + e.getMessage(), e.getErrorCode());
        } finally {
            if (conn != null) {
                db.cerrarConexion();
            }
        }
    }

    @Override
    public List<String[]> getAtrAvances(String[] atributos, String atrs) {
        Connection conn = null;
        List<String[]> resultList = new ArrayList<>();

        try {
            conn = db.establecerConexion();
            String sql = "SELECT " + atrs + " FROM avances";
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
            System.err.println("Error al obtener atributos de avances: " + e.getMessage());
        } finally {
            if (conn != null) {
                db.cerrarConexion();
            }
        }

        return resultList;
    }
}
