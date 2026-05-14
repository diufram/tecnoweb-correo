package com.tecnoweb.correo.depositos;

import com.tecnoweb.correo.client.ClientDB;
import com.tecnoweb.correo.help.MyException;


import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class DepositoRepositoryImpl implements DepositoRepository {

    private ClientDB db;

    public DepositoRepositoryImpl() {
        this.db = new ClientDB();
    }

    @Override
    public List<DepositoDTO> getAllDepositos() {
        Connection conn = null;
        List<DepositoDTO> depositos = new ArrayList<>();

        try {
            conn = db.establecerConexion();
            String sql = "SELECT * FROM depositos";
            PreparedStatement stmt = conn.prepareStatement(sql);

            ResultSet rs = stmt.executeQuery();
            while (rs.next()) {
                DepositoDTO d = new DepositoDTO();
                d.setId(rs.getString("id"));
                d.setComprobante(rs.getString("comprobante"));
                d.setMonto(rs.getDouble("monto"));
                d.setSaldo(rs.getDouble("saldo"));
                d.setTipoPago(rs.getString("tipo_pago"));
                d.setReserva_id(rs.getString("reserva_id"));
                depositos.add(d);
            }
        } catch (SQLException e) {
            throw new MyException("Error al obtener los depósitos", e.getErrorCode());
        } finally {
            if (conn != null) {
                db.cerrarConexion();
            }
        }

        return depositos;
    }

    @Override
    public DepositoDTO findDeposito(String id) {
        Connection conn = null;
        DepositoDTO deposito = null;

        try {
            conn = db.establecerConexion();
            String sql = "SELECT * FROM depositos WHERE id = ?";
            PreparedStatement stmt = conn.prepareStatement(sql);
            stmt.setInt(1, Integer.parseInt(id));

            ResultSet rs = stmt.executeQuery();
            if (rs.next()) {
                deposito = new DepositoDTO();
                deposito.setId(rs.getString("id"));
                deposito.setComprobante(rs.getString("comprobante"));
                deposito.setMonto(rs.getDouble("monto"));
                deposito.setSaldo(rs.getDouble("saldo"));
                deposito.setTipoPago(rs.getString("tipo_pago"));
                deposito.setReserva_id(rs.getString("reserva_id"));
            } else {
                throw new MyException("Depósito no encontrado con ID: " + id, 0);
            }
        } catch (SQLException e) {
            throw new MyException("Error al buscar el depósito: " + e.getMessage(), e.getErrorCode());
        } finally {
            if (conn != null) {
                db.cerrarConexion();
            }
        }

        return deposito;
    }

    @Override
    public DepositoDTO createDeposito(String comprobante, double monto, double saldo, String tipo_pago, String reserva_id) {
        Connection conn = null;

        try {
            conn = db.establecerConexion();
            String sql = "INSERT INTO depositos (comprobante, monto, saldo, tipo_pago, reserva_id) VALUES (?, ?, ?, ?, ?)";
            PreparedStatement stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
            stmt.setString(1, comprobante);
            stmt.setDouble(2, monto);
            stmt.setDouble(3, saldo);
            stmt.setString(4, tipo_pago);
            stmt.setLong(5, Integer.parseInt(reserva_id));

            int rows = stmt.executeUpdate();
            if (rows == 0) {
                throw new MyException("No se pudo crear el depósito", 0);
            }

            ResultSet rs = stmt.getGeneratedKeys();
            if (rs.next()) {
                String id = rs.getString(1);
                return findDeposito(id);
            } else {
                throw new MyException("No se pudo obtener el ID del nuevo depósito", 0);
            }
        } catch (SQLException e) {
            throw new MyException("Error al crear el depósito: " + e.getMessage(), e.getErrorCode());
        } finally {
            if (conn != null) {
                db.cerrarConexion();
            }
        }
    }

    @Override
    public DepositoDTO updateDeposito(DepositoDTO deposito) {
        Connection conn = null;

        try {
            conn = db.establecerConexion();
            String sql = "UPDATE depositos SET comprobante = ?, monto = ?, saldo = ?, tipo_pago = ?, reserva_id = ? WHERE id = ?";
            PreparedStatement stmt = conn.prepareStatement(sql);

            stmt.setString(1, deposito.getComprobante());
            stmt.setDouble(2, deposito.getMonto());
            stmt.setDouble(3, deposito.getSaldo());
            stmt.setString(4, deposito.getTipoPago());
            stmt.setLong(5, Integer.parseInt(deposito.getReserva_id()));
            stmt.setInt(6, Integer.parseInt(deposito.getId()));

            int rows = stmt.executeUpdate();
            if (rows > 0) {
                return findDeposito(deposito.getId());
            } else {
                throw new MyException("Depósito no encontrado con ID: " + deposito.getId(), 0);
            }
        } catch (SQLException e) {
            throw new MyException("Error al actualizar el depósito: " + e.getMessage(), e.getErrorCode());
        } finally {
            if (conn != null) {
                db.cerrarConexion();
            }
        }
    }

    @Override
    public boolean deleteDepositoById(String id) {
        Connection conn = null;

        try {
            conn = db.establecerConexion();
            String sql = "DELETE FROM depositos WHERE id = ?";
            PreparedStatement stmt = conn.prepareStatement(sql);
            stmt.setInt(1, Integer.parseInt(id));

            int rows = stmt.executeUpdate();
            return rows > 0;
        } catch (SQLException e) {
            throw new MyException("Error al eliminar el depósito: " + e.getMessage(), e.getErrorCode());
        } finally {
            if (conn != null) {
                db.cerrarConexion();
            }
        }
    }

    @Override
    public List<String[]> getAtrDepositos(String[] atributos, String atrs) {
        Connection conn = null;
        List<String[]> result = new ArrayList<>();

        try {
            conn = db.establecerConexion();
            String sql = "SELECT " + atrs + " FROM depositos";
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
            System.err.println("Error al obtener atributos de depósitos: " + e.getMessage());
        } finally {
            if (conn != null) {
                db.cerrarConexion();
            }
        }

        return result;
    }
}
