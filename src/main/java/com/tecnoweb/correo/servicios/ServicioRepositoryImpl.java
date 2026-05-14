
package com.tecnoweb.correo.servicios;

import com.tecnoweb.correo.client.ClientDB;
import com.tecnoweb.correo.help.MyException;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/**
 *
 * @author isais
 */
public class ServicioRepositoryImpl implements ServicioRepository {

    private ClientDB db;

    public ServicioRepositoryImpl() {
        this.db = new ClientDB();
    }

    @Override
    public List<ServicioDTO> getAllServicios() {
        Connection conn = null;
        List<ServicioDTO> servicios = new ArrayList<>();

        try {
            conn = db.establecerConexion();
            String sql = "SELECT * FROM servicios";
            PreparedStatement stmt = conn.prepareStatement(sql);

            ResultSet rs = stmt.executeQuery();
            while (rs.next()) {
                ServicioDTO servicio = new ServicioDTO();
                servicio.setId(rs.getString("id"));
                servicio.setNombre(rs.getString("nombre"));
                servicio.setDetalles(rs.getString("detalles"));
                servicio.setPrecio(rs.getDouble("precio"));
                servicios.add(servicio);
            }
        } catch (SQLException e) {
            throw new MyException("Error al obtener servicios de la base de datos", e.getErrorCode());
        } finally {
            if (conn != null) {
                db.cerrarConexion();
            }
        }

        return servicios;
    }

    @Override
    public ServicioDTO findServicio(String id) {
        Connection conn = null;
        ServicioDTO servicio = null;

        try {
            conn = db.establecerConexion();
            String sql = "SELECT * FROM servicios WHERE id = ?";
            PreparedStatement stmt = conn.prepareStatement(sql);
            stmt.setInt(1, Integer.parseInt(id));

            ResultSet rs = stmt.executeQuery();
            if (rs.next()) {
                servicio = new ServicioDTO();
                servicio.setId(rs.getString("id"));
                servicio.setNombre(rs.getString("nombre"));
                servicio.setDetalles(rs.getString("detalles"));
                servicio.setPrecio(rs.getDouble("precio"));
            } else {
                throw new MyException("Servicio no encontrado con id: " + id, 0);
            }
        } catch (SQLException e) {
            throw new MyException("Error al buscar el servicio: " + e.getMessage(), e.getErrorCode());
        } finally {
            if (conn != null) {
                db.cerrarConexion();
            }
        }

        return servicio;
    }

    @Override
    public ServicioDTO createServicio(String nombre, String detalles, Double precio) {
        Connection conn = null;

        try {
            conn = db.establecerConexion();
            String sql = "INSERT INTO servicios (nombre, detalles, precio) VALUES (?, ?, ?)";
            PreparedStatement stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);

            stmt.setString(1, nombre);
            stmt.setString(2, detalles);
            stmt.setDouble(3, precio);

            int rowsAffected = stmt.executeUpdate();
            if (rowsAffected == 0) {
                throw new MyException("No se pudo crear el servicio", 0);
            }

            ResultSet rs = stmt.getGeneratedKeys();
            if (rs.next()) {
                String id = rs.getString(1);
                return findServicio(id);
            } else {
                throw new MyException("No se pudo obtener el ID del nuevo servicio", 0);
            }
        } catch (SQLException e) {
            throw new MyException("Error al crear el servicio: " + e.getMessage(), e.getErrorCode());
        } finally {
            if (conn != null) {
                db.cerrarConexion();
            }
        }
    }

    @Override
    public ServicioDTO updateServicio(ServicioDTO servicio) {
        Connection conn = null;

        try {
            conn = db.establecerConexion();
            String sql = "UPDATE servicios SET nombre = ?, detalles = ?, precio = ? WHERE id = ?";
            PreparedStatement stmt = conn.prepareStatement(sql);

            stmt.setString(1, servicio.getNombre());
            stmt.setString(2, servicio.getDetalles());
            stmt.setDouble(3, servicio.getPrecio());
            stmt.setInt(4, Integer.parseInt(servicio.getId()));

            int rowsAffected = stmt.executeUpdate();
            if (rowsAffected > 0) {
                return findServicio(servicio.getId());
            } else {
                throw new MyException("Servicio no encontrado con id: " + servicio.getId(), 0);
            }
        } catch (SQLException e) {
            throw new MyException("Error al actualizar el servicio: " + e.getMessage(), e.getErrorCode());
        } finally {
            if (conn != null) {
                db.cerrarConexion();
            }
        }
    }

    @Override
    public boolean deleteServicioById(String id) {
        Connection conn = null;

        try {
            conn = db.establecerConexion();
            String sql = "DELETE FROM servicios WHERE id = ?";
            PreparedStatement stmt = conn.prepareStatement(sql);
            stmt.setString(1, id);

            int rowsAffected = stmt.executeUpdate();
            return rowsAffected > 0;
        } catch (SQLException e) {
            throw new MyException("Error al eliminar el servicio: " + e.getMessage(), e.getErrorCode());
        } finally {
            if (conn != null) {
                db.cerrarConexion();
            }
        }
    }

    @Override
    public List<String[]> getAtrServicios(String[] atributos, String atrs) {
        Connection conn = null;
        List<String[]> resultList = new ArrayList<>();

        try {
            conn = db.establecerConexion();
            String sql = "SELECT " + atrs + " FROM servicios";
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
            System.err.println("Error al obtener atributos de servicios: " + e.getMessage());
        } finally {
            if (conn != null) {
                db.cerrarConexion();
            }
        }

        return resultList;
    }
}
