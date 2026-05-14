package com.tecnoweb.correo.clientes;

import com.tecnoweb.correo.client.ClientDB;
import com.tecnoweb.correo.help.MyException;


import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class ClienteRepositoryImpl implements ClienteRepository {

    private ClientDB db;

    public ClienteRepositoryImpl() {
        this.db = new ClientDB();
    }

    @Override
    public List<ClienteDTO> getAllClientes() {
        Connection conn = null;
        List<ClienteDTO> clientes = new ArrayList<>();

        try {
            conn = db.establecerConexion();
            String sql = "SELECT * FROM clientes";
            PreparedStatement stmt = conn.prepareStatement(sql);

            ResultSet rs = stmt.executeQuery();
            while (rs.next()) {
                ClienteDTO cliente = new ClienteDTO();
                cliente.setId(rs.getString("id"));
                cliente.setNombres(rs.getString("nombres"));
                cliente.setApellidos(rs.getString("apellidos"));
                cliente.setEmail(rs.getString("email"));
                cliente.setNit(rs.getString("nit"));
                clientes.add(cliente);
            }
        } catch (SQLException e) {
            throw new MyException("Error al obtener clientes de la base de datos", e.getErrorCode());
        } finally {
            if (conn != null) {
                db.cerrarConexion();
            }
        }

        return clientes;
    }

    @Override
    public ClienteDTO findCliente(String id) {
        Connection conn = null;
        ClienteDTO cliente = null;

        try {
            conn = db.establecerConexion();
            String sql = "SELECT * FROM clientes WHERE id = ?";
            PreparedStatement stmt = conn.prepareStatement(sql);
            stmt.setInt(1, Integer.parseInt(id));

            ResultSet rs = stmt.executeQuery();
            if (rs.next()) {
                cliente = new ClienteDTO();
                cliente.setId(rs.getString("id"));
                cliente.setNombres(rs.getString("nombres"));
                cliente.setApellidos(rs.getString("apellidos"));
                cliente.setEmail(rs.getString("email"));
                cliente.setNit(rs.getString("nit"));
            } else {
                throw new MyException("Cliente no encontrado con ID: " + id, 0);
            }
        } catch (SQLException e) {
            throw new MyException("Error al buscar el cliente: " + e.getMessage(), e.getErrorCode());
        } finally {
            if (conn != null) {
                db.cerrarConexion();
            }
        }

        return cliente;
    }

    @Override
    public ClienteDTO createCliente(String nombres, String apellidos, String email, String nit) {
        Connection conn = null;

        try {
            conn = db.establecerConexion();
            String sql = "INSERT INTO clientes (nombres, apellidos, email, nit) VALUES (?, ?, ?, ?)";
            PreparedStatement stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
            stmt.setString(1, nombres);
            stmt.setString(2, apellidos);
            stmt.setString(3, email);
            stmt.setString(4, nit);

            int rowsAffected = stmt.executeUpdate();
            if (rowsAffected == 0) {
                throw new MyException("No se pudo crear el cliente", 0);
            }

            ResultSet rs = stmt.getGeneratedKeys();
            if (rs.next()) {
                String id = rs.getString(1);
                return findCliente(id);
            } else {
                throw new MyException("No se pudo obtener el ID del nuevo cliente", 0);
            }
        } catch (SQLException e) {
            throw new MyException("Error al crear el cliente: " + e.getMessage(), e.getErrorCode());
        } finally {
            if (conn != null) {
                db.cerrarConexion();
            }
        }
    }

    @Override
    public ClienteDTO updateCliente(ClienteDTO cliente) {
        Connection conn = null;

        try {
            conn = db.establecerConexion();
            String sql = "UPDATE clientes SET nombres = ?, apellidos = ?, email = ?, nit = ? WHERE id = ?";
            PreparedStatement stmt = conn.prepareStatement(sql);

            stmt.setString(1, cliente.getNombres());
            stmt.setString(2, cliente.getApellidos());
            stmt.setString(3, cliente.getEmail());
            stmt.setString(4, cliente.getNit());
            stmt.setInt(5, Integer.parseInt(cliente.getId()));

            int rowsAffected = stmt.executeUpdate();
            if (rowsAffected > 0) {
                return findCliente(cliente.getId());
            } else {
                throw new MyException("Cliente no encontrado con ID: " + cliente.getId(), 0);
            }
        } catch (SQLException e) {
            throw new MyException("Error al actualizar el cliente: " + e.getMessage(), e.getErrorCode());
        } finally {
            if (conn != null) {
                db.cerrarConexion();
            }
        }
    }

    @Override
    public boolean deleteClienteById(String id) {
        Connection conn = null;

        try {
            conn = db.establecerConexion();
            String sql = "DELETE FROM clientes WHERE id = ?";
            PreparedStatement stmt = conn.prepareStatement(sql);
            stmt.setInt(1, Integer.parseInt(id));

            int rowsAffected = stmt.executeUpdate();
            return rowsAffected > 0;
        } catch (SQLException e) {
            throw new MyException("Error al eliminar el cliente: " + e.getMessage(), e.getErrorCode());
        } finally {
            if (conn != null) {
                db.cerrarConexion();
            }
        }
    }

    @Override
    public List<String[]> getAtrClientes(String[] atributos, String atrs) {
        Connection conn = null;
        List<String[]> resultList = new ArrayList<>();

        try {
            conn = db.establecerConexion();
            String sql = "SELECT " + atrs + " FROM clientes";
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
            System.err.println("Error al obtener atributos de clientes: " + e.getMessage());
        } finally {
            if (conn != null) {
                db.cerrarConexion();
            }
        }

        return resultList;
    }
}
