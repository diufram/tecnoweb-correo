package com.tecnoweb.correo.presupuestos;


import com.tecnoweb.correo.client.ClientDB;
import com.tecnoweb.correo.help.MyException;
import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class PresupuestoRepositoryImpl implements PresupuestoRepository {

    private ClientDB db;

    public PresupuestoRepositoryImpl() {
        this.db = new ClientDB();
    }

    @Override
    public List<PresupuestoDTO> getAllPresupuestos() {
        Connection conn = null;
        List<PresupuestoDTO> presupuestos = new ArrayList<>();

        try {
            conn = db.establecerConexion();
            String sql = "SELECT * FROM presupuestos";
            PreparedStatement stmt = conn.prepareStatement(sql);

            ResultSet rs = stmt.executeQuery();
            while (rs.next()) {
                PresupuestoDTO presupuesto = new PresupuestoDTO();
                presupuesto.setId(rs.getString("id"));
                presupuesto.setDetalles(rs.getString("detalles"));
                presupuesto.setMonto(rs.getDouble("monto"));
                presupuesto.setTelefono(rs.getString("telefono"));
                presupuesto.setEmail(rs.getString("email"));
                presupuesto.setServicio(rs.getString("servicio_id"));
                presupuestos.add(presupuesto);
            }
        } catch (SQLException e) {
            throw new MyException("Error al obtener presupuestos de la base de datos", e.getErrorCode());
        } finally {
            if (conn != null) {
                db.cerrarConexion();
            }
        }

        return presupuestos;
    }

    @Override
    public PresupuestoDTO findPresupuesto(String id) {
        Connection conn = null;
        PresupuestoDTO presupuesto = null;

        try {
            conn = db.establecerConexion();
            String sql = "SELECT * FROM presupuestos WHERE id = ?";
            PreparedStatement stmt = conn.prepareStatement(sql);
            stmt.setInt(1, Integer.parseInt(id));

            ResultSet rs = stmt.executeQuery();
            if (rs.next()) {
                presupuesto = new PresupuestoDTO();
                presupuesto.setId(rs.getString("id"));
                presupuesto.setDetalles(rs.getString("detalles"));
                presupuesto.setTelefono(rs.getString("telefono"));
                presupuesto.setEmail(rs.getString("email"));
                presupuesto.setServicio(rs.getString("servicio_id"));
                presupuesto.setMonto(rs.getDouble("monto"));
            } else {
                throw new MyException("Presupuesto no encontrado con ID: " + id, 0);
            }
        } catch (SQLException e) {
            throw new MyException("Error al buscar el presupuesto: " + e.getMessage(), e.getErrorCode());
        } finally {
            if (conn != null) {
                db.cerrarConexion();
            }
        }

        return presupuesto;
    }

    @Override
    public PresupuestoDTO createPresupuesto(String detalles, Double monto, String telefono, String email, String servicio_id) {
        Connection conn = null;

        try {
            conn = db.establecerConexion();
            String sql = "INSERT INTO presupuestos (detalles, monto, telefono, email, servicio_id) VALUES (?, ?, ?, ?, ?)";
            PreparedStatement stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
            stmt.setString(1, detalles);
            stmt.setDouble(2, monto);
            stmt.setString(3, telefono);
            stmt.setString(4, email);
            stmt.setLong(5, Integer.parseInt(servicio_id));

            int rowsAffected = stmt.executeUpdate();
            if (rowsAffected == 0) {
                throw new MyException("No se pudo crear el presupuesto", 0);
            }

            ResultSet rs = stmt.getGeneratedKeys();
            if (rs.next()) {
                String id = rs.getString(1);
                return findPresupuesto(id);
            } else {
                throw new MyException("No se pudo obtener el ID del nuevo presupuesto", 0);
            }
        } catch (SQLException e) {
            throw new MyException("Error al crear el presupuesto: " + e.getMessage(), e.getErrorCode());
        } finally {
            if (conn != null) {
                db.cerrarConexion();
            }
        }
    }

    @Override
    public PresupuestoDTO updatePresupuesto(PresupuestoDTO presupuesto) {
        Connection conn = null;

        try {
            conn = db.establecerConexion();
            String sql = "UPDATE presupuestos SET detalles = ?, monto = ?, telefono = ?, email = ?, servicio_id = ? WHERE id = ?";
            PreparedStatement stmt = conn.prepareStatement(sql);

            stmt.setString(1, presupuesto.getDetalles());
            stmt.setDouble(2, presupuesto.getMonto());
            stmt.setString(3, presupuesto.getTelefono());
            stmt.setString(4, presupuesto.getEmail());
            stmt.setLong(5, Integer.parseInt(presupuesto.getServicio()));
            stmt.setInt(6, Integer.parseInt(presupuesto.getId()));

            int rowsAffected = stmt.executeUpdate();
            if (rowsAffected > 0) {
                return findPresupuesto(presupuesto.getId());
            } else {
                throw new MyException("Presupuesto no encontrado con ID: " + presupuesto.getId(), 0);
            }
        } catch (SQLException e) {
            throw new MyException("Error al actualizar el presupuesto: " + e.getMessage(), e.getErrorCode());
        } finally {
            if (conn != null) {
                db.cerrarConexion();
            }
        }
    }

    @Override
    public boolean deletePresupuestoById(String id) {
        Connection conn = null;

        try {
            conn = db.establecerConexion();
            String sql = "DELETE FROM presupuestos WHERE id = ?";
            PreparedStatement stmt = conn.prepareStatement(sql);
            stmt.setInt(1, Integer.parseInt(id));

            int rowsAffected = stmt.executeUpdate();
            return rowsAffected > 0;
        } catch (SQLException e) {
            throw new MyException("Error al eliminar el presupuesto: " + e.getMessage(), e.getErrorCode());
        } finally {
            if (conn != null) {
                db.cerrarConexion();
            }
        }
    }

    @Override
    public List<String[]> getAtrPresupuestos(String[] atributos, String atrs) {
        Connection conn = null;
        List<String[]> resultList = new ArrayList<>();

        try {
            conn = db.establecerConexion();
            String sql = "SELECT " + atrs + " FROM presupuestos";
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
            System.err.println("Error al obtener atributos de presupuestos: " + e.getMessage());
        } finally {
            if (conn != null) {
                db.cerrarConexion();
            }
        }

        return resultList;
    }
}
