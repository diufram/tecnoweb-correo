package com.tecnoweb.correo.roles;

import com.tecnoweb.correo.client.ClientDB;
import com.tecnoweb.correo.help.MyException;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class RoleRepositoryImpl implements RoleRepository {

    private ClientDB db;

    public RoleRepositoryImpl() {
        this.db = new ClientDB();
    }

    @Override
    public List<RoleDTO> getAllRoles() {
        Connection conn = null;
        List<RoleDTO> roles = new ArrayList<>();

        try {
            conn = db.establecerConexion();
            String sql = "SELECT * FROM roles";
            PreparedStatement stmt = conn.prepareStatement(sql);

            ResultSet rs = stmt.executeQuery();
            while (rs.next()) {
                RoleDTO role = new RoleDTO();
                role.setId(rs.getString("id"));
                role.setNombre(rs.getString("nombre"));
                role.setDescripcion(rs.getString("descripcion"));
                roles.add(role);
            }
        } catch (SQLException e) {
            throw new MyException("Error al obtener roles de la base de datos", e.getErrorCode());
        } finally {
            if (conn != null) {
                db.cerrarConexion();
            }
        }

        return roles;
    }

    @Override
    public RoleDTO findRole(String id) {
        Connection conn = null;
        RoleDTO role = null;

        try {
            conn = db.establecerConexion();
            String sql = "SELECT * FROM roles WHERE id = ?";
            PreparedStatement stmt = conn.prepareStatement(sql);
            stmt.setInt(1, Integer.parseInt(id));

            ResultSet rs = stmt.executeQuery();
            if (rs.next()) {
                role = new RoleDTO();
                role.setId(rs.getString("id"));
                role.setNombre(rs.getString("nombre"));
                role.setDescripcion(rs.getString("descripcion"));
            } else {
                throw new MyException("Rol no encontrado con ID: " + id, 0);
            }
        } catch (SQLException e) {
            throw new MyException("Error al buscar el rol: " + e.getMessage(), e.getErrorCode());
        } finally {
            if (conn != null) {
                db.cerrarConexion();
            }
        }

        return role;
    }

    @Override
    public RoleDTO createRole(String nombre, String descripcion) {
        Connection conn = null;

        try {
            conn = db.establecerConexion();
            String sql = "INSERT INTO roles (nombre, descripcion) VALUES (?, ?)";
            PreparedStatement stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
            stmt.setString(1, nombre);
            stmt.setString(2, descripcion);

            int rowsAffected = stmt.executeUpdate();
            if (rowsAffected == 0) {
                throw new MyException("No se pudo crear el rol", 0);
            }

            ResultSet rs = stmt.getGeneratedKeys();
            if (rs.next()) {
                String id = rs.getString(1);
                return findRole(id);
            } else {
                throw new MyException("No se pudo obtener el ID del nuevo rol", 0);
            }
        } catch (SQLException e) {
            throw new MyException("Error al crear el rol: " + e.getMessage(), e.getErrorCode());
        } finally {
            if (conn != null) {
                db.cerrarConexion();
            }
        }
    }

    @Override
    public RoleDTO updateRole(RoleDTO role) {
        Connection conn = null;

        try {
            conn = db.establecerConexion();
            String sql = "UPDATE roles SET nombre = ?, descripcion = ? WHERE id = ?";
            PreparedStatement stmt = conn.prepareStatement(sql);

            stmt.setString(1, role.getNombre());
            stmt.setString(2, role.getDescripcion());
            stmt.setInt(3, Integer.parseInt(role.getId()));

            int rowsAffected = stmt.executeUpdate();
            if (rowsAffected > 0) {
                return findRole(role.getId());
            } else {
                throw new MyException("Rol no encontrado con el ID: " + role.getId(), 0);
            }
        } catch (SQLException e) {
            throw new MyException("Error al actualizar el rol: " + e.getMessage(), e.getErrorCode());
        } finally {
            if (conn != null) {
                db.cerrarConexion();
            }
        }
    }

    @Override
    public boolean deleteRoleById(String id) {
        Connection conn = null;

        try {
            conn = db.establecerConexion();
            String sql = "DELETE FROM roles WHERE id = ?";
            PreparedStatement stmt = conn.prepareStatement(sql);
            stmt.setInt(1, Integer.parseInt(id));

            int rowsAffected = stmt.executeUpdate();
            return rowsAffected > 0;
        } catch (SQLException e) {
            throw new MyException("Error al eliminar el rol: " + e.getMessage(), e.getErrorCode());
        } finally {
            if (conn != null) {
                db.cerrarConexion();
            }
        }
    }

    @Override
    public List<String[]> getAtrRoles(String[] atributos, String atrs) {
        Connection conn = null;
        List<String[]> resultList = new ArrayList<>();

        try {
            conn = db.establecerConexion();
            String sql = "SELECT " + atrs + " FROM roles";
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
            System.err.println("Error al obtener atributos de roles: " + e.getMessage());
        } finally {
            if (conn != null) {
                db.cerrarConexion();
            }
        }

        return resultList;
    }
}
