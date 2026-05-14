package com.tecnoweb.correo.pagos;

import com.tecnoweb.correo.client.ClientDB;
import com.tecnoweb.correo.help.MyException;


import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class PagoRepositoryImpl implements PagoRepository {

    private ClientDB db;

    public PagoRepositoryImpl() {
        this.db = new ClientDB();
    }

    @Override
    public List<PagoDTO> getAllPagos() {
        Connection conn = null;
        List<PagoDTO> pagos = new ArrayList<>();

        try {
            conn = db.establecerConexion();
            String sql = "SELECT * FROM pagos";
            PreparedStatement stmt = conn.prepareStatement(sql);

            ResultSet rs = stmt.executeQuery();
            while (rs.next()) {
                PagoDTO p = new PagoDTO();
                p.setId(rs.getString("id"));
                p.setFecha(rs.getString("fecha"));
                p.setComprobante(rs.getString("comprobante"));
                p.setMonto(rs.getDouble("monto"));
                p.setSaldo(rs.getDouble("saldo"));
                p.setTotal(rs.getDouble("total"));
                p.setReserva_id(rs.getString("reserva_id"));
                pagos.add(p);
            }
        } catch (SQLException e) {
            throw new MyException("Error al obtener los pagos", e.getErrorCode());
        } finally {
            if (conn != null) db.cerrarConexion();
        }

        return pagos;
    }

    @Override
    public PagoDTO findPago(String id) {
        Connection conn = null;
        PagoDTO pago = null;

        try {
            conn = db.establecerConexion();
            String sql = "SELECT * FROM pagos WHERE id = ?";
            PreparedStatement stmt = conn.prepareStatement(sql);
            stmt.setInt(1, Integer.parseInt(id));

            ResultSet rs = stmt.executeQuery();
            if (rs.next()) {
                pago = new PagoDTO();
                pago.setId(rs.getString("id"));
                pago.setFecha(rs.getString("fecha"));
                pago.setComprobante(rs.getString("comprobante"));
                pago.setMonto(rs.getDouble("monto"));
                pago.setSaldo(rs.getDouble("saldo"));
                pago.setTotal(rs.getDouble("total"));
                pago.setReserva_id(rs.getString("reserva_id"));
            } else {
                throw new MyException("Pago no encontrado con ID: " + id, 0);
            }
        } catch (SQLException e) {
            throw new MyException("Error al buscar el pago: " + e.getMessage(), e.getErrorCode());
        } finally {
            if (conn != null) db.cerrarConexion();
        }

        return pago;
    }

    @Override
    public PagoDTO createPago(String fecha, String comprobante, double monto, double saldo, double total, String reserva_id) {
        Connection conn = null;

        try {
            conn = db.establecerConexion();
            String sql = "INSERT INTO pagos (fecha, comprobante, monto, saldo, total, reserva_id) VALUES (?, ?, ?, ?, ?, ?)";
            PreparedStatement stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
            stmt.setString(1, fecha);
            stmt.setString(2, comprobante);
            stmt.setDouble(3, monto);
            stmt.setDouble(4, saldo);
            stmt.setDouble(5, total);
            stmt.setLong(6, Integer.parseInt(reserva_id));

            int rows = stmt.executeUpdate();
            if (rows == 0) throw new MyException("No se pudo crear el pago", 0);

            ResultSet rs = stmt.getGeneratedKeys();
            if (rs.next()) {
                String id = rs.getString(1);
                return findPago(id);
            } else {
                throw new MyException("No se pudo obtener el ID del nuevo pago", 0);
            }
        } catch (SQLException e) {
            throw new MyException("Error al crear el pago: " + e.getMessage(), e.getErrorCode());
        } finally {
            if (conn != null) db.cerrarConexion();
        }
    }

    @Override
    public PagoDTO updatePago(PagoDTO pago) {
        Connection conn = null;

        try {
            conn = db.establecerConexion();
            String sql = "UPDATE pagos SET fecha = ?, comprobante = ?, monto = ?, saldo = ?, total = ?, reserva_id = ? WHERE id = ?";
            PreparedStatement stmt = conn.prepareStatement(sql);

            stmt.setString(1, pago.getFecha());
            stmt.setString(2, pago.getComprobante());
            stmt.setDouble(3, pago.getMonto());
            stmt.setDouble(4, pago.getSaldo());
            stmt.setDouble(5, pago.getTotal());
            stmt.setLong(6, Integer.parseInt(pago.getReserva_id()));
            stmt.setInt(7, Integer.parseInt(pago.getId()));

            int rows = stmt.executeUpdate();
            if (rows > 0) {
                return findPago(pago.getId());
            } else {
                throw new MyException("Pago no encontrado con ID: " + pago.getId(), 0);
            }
        } catch (SQLException e) {
            throw new MyException("Error al actualizar el pago: " + e.getMessage(), e.getErrorCode());
        } finally {
            if (conn != null) db.cerrarConexion();
        }
    }

    @Override
    public boolean deletePagoById(String id) {
        Connection conn = null;

        try {
            conn = db.establecerConexion();
            String sql = "DELETE FROM pagos WHERE id = ?";
            PreparedStatement stmt = conn.prepareStatement(sql);
            stmt.setInt(1, Integer.parseInt(id));

            int rows = stmt.executeUpdate();
            return rows > 0;
        } catch (SQLException e) {
            throw new MyException("Error al eliminar el pago: " + e.getMessage(), e.getErrorCode());
        } finally {
            if (conn != null) db.cerrarConexion();
        }
    }

    @Override
    public List<String[]> getAtrPagos(String[] atributos, String atrs) {
        Connection conn = null;
        List<String[]> result = new ArrayList<>();

        try {
            conn = db.establecerConexion();
            String sql = "SELECT " + atrs + " FROM pagos";
            PreparedStatement stmt = conn.prepareStatement(sql);

            ResultSet rs = stmt.executeQuery();
            while (rs.next()) {
                String[] fila = new String[atributos.length];
                for (int i = 0; i < atributos.length; i++) {
                    fila[i] = rs.getString(atributos[i]);
                }
                result.add(fila);
            }
        } catch (SQLException e) {
            System.err.println("Error al obtener atributos de pagos: " + e.getMessage());
        } finally {
            if (conn != null) db.cerrarConexion();
        }

        return result;
    }
}
