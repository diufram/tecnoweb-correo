/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.tecnoweb.correo.dato.User;

import com.tecnoweb.correo.client.ClientDB;
import com.tecnoweb.correo.dato.User.dto.UserDTO;
import com.tecnoweb.correo.help.MyException;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

public class UserRepositoryImpl implements UserRepository {

    private ClientDB db;

    public UserRepositoryImpl() {
        this.db = new ClientDB();
    }

    @Override
    public List<UserDTO> getAllUsers() {
        Connection conn = null;
        List<UserDTO> userList = new ArrayList<>();

        try {
            conn = db.establecerConexion();
            String sql = "SELECT * FROM users";
            PreparedStatement stmt = conn.prepareStatement(sql);

            ResultSet rs = stmt.executeQuery();
            while (rs.next()) {
                UserDTO user = new UserDTO();
                user.setId(rs.getString("id"));
                user.setCi(rs.getString("ci"));
                user.setNombres(rs.getString("nombres"));
                user.setApellidos(rs.getString("apellidos"));
                user.setEmail(rs.getString("email"));
                user.setPassword(rs.getString("password"));
                user.setRol_id(rs.getLong("rol_id"));
                user.setEstado(rs.getBoolean("estado"));
                userList.add(user);
            }
        } catch (SQLException e) {
            throw new MyException("Error al obtener usuarios de la base de datos", e.getErrorCode());
        } finally {
            if (conn != null) {
                db.cerrarConexion();
            }
        }
        System.out.println("Cantidad de registros de usuarios: " + userList.size());
        return userList;
    }

    @Override
    public UserDTO findUser(String id) {
        Connection conn = null;
        UserDTO user = null;
        try {
            conn = db.establecerConexion();
            String sql = "SELECT * FROM users WHERE id = ?";
            PreparedStatement stmt = conn.prepareStatement(sql);
            stmt.setInt(1, Integer.parseInt(id));

            ResultSet rs = stmt.executeQuery();

            if (rs.next()) {
                user = new UserDTO();
                user.setId(rs.getString("id"));
                user.setCi(rs.getString("ci"));
                user.setNombres(rs.getString("nombres"));
                user.setApellidos(rs.getString("apellidos"));
                user.setEmail(rs.getString("email"));
                user.setPassword(rs.getString("password"));
                user.setRol_id(rs.getLong("rol_id"));
                user.setEstado(rs.getBoolean("estado"));
            } else {
                throw new MyException("Usuario no encontrado con el ID: " + id, 0);
            }
            return user;
        } catch (SQLException e) {
            throw new MyException("Error al buscar el usuario: " + e.getMessage(), e.getErrorCode());
        } finally {
            if (conn != null) {
                db.cerrarConexion();
            }
        }
    }

    @Override
    public UserDTO createUser(String ci, String nombres, String apellidos, String email, String password, Long rol_id) {
        Connection conn = null;
        try {
            conn = db.establecerConexion();
            String sql = "INSERT INTO users (ci, nombres, apellidos, email, password, estado, rol_id) VALUES (?, ?, ?, ?, ?, true, ?)";
            PreparedStatement stmt = conn.prepareStatement(sql);
            stmt.setString(1, ci);
            stmt.setString(2, nombres);
            stmt.setString(3, apellidos);
            stmt.setString(4, email);
            stmt.setString(5, password);
            stmt.setLong(6, rol_id);

            int rowsAffected = stmt.executeUpdate();
            if (rowsAffected > 0) {
                String findSql = "SELECT * FROM users ORDER BY id DESC LIMIT 1";
                PreparedStatement findStmt = conn.prepareStatement(findSql);
                ResultSet rs = findStmt.executeQuery();
                if (rs.next()) {
                    UserDTO user = new UserDTO();
                    user.setId(rs.getString("id"));
                    user.setCi(rs.getString("ci"));
                    user.setNombres(rs.getString("nombres"));
                    user.setApellidos(rs.getString("apellidos"));
                    user.setEmail(rs.getString("email"));
                    user.setPassword(rs.getString("password"));
                    user.setEstado(rs.getBoolean("estado"));
                    user.setRol_id(rs.getLong("rol_id"));
                    return user;
                } else {
                    throw new MyException("Falla al obtener al nuevo usuario", 0);
                }
            } else {
                throw new MyException("Usuario no creado", 0);
            }
        } catch (SQLException e) {
            throw new MyException("Error al crear usuario: " + e.getMessage(), e.getErrorCode());
        } finally {
            if (conn != null) {
                db.cerrarConexion();
            }
        }
    }

    @Override
    public UserDTO updateUser(UserDTO user) {
        Connection conn = null;
        try {
            conn = db.establecerConexion();
            String sql = "UPDATE users SET ci = ?, nombres = ?, apellidos = ?, email = ?, password = ?, rol_id = ?, estado = ? WHERE id = ?";
            PreparedStatement stmt = conn.prepareStatement(sql);

            stmt.setString(1, user.getCi());
            stmt.setString(2, user.getNombres());
            stmt.setString(3, user.getApellidos());
            stmt.setString(4, user.getEmail());
            stmt.setString(5, user.getPassword());
            stmt.setLong(6, user.getRol_id());
            stmt.setBoolean(7, user.getEstado());
            stmt.setInt(8, Integer.parseInt(user.getId()));

            int rowsAffected = stmt.executeUpdate();
            if (rowsAffected > 0) {
                return findUser(user.getId());
            } else {
                throw new MyException("Usuario no encontrado con el ID: " + user.getId(), 0);
            }
        } catch (SQLException e) {
            throw new MyException("Error al actualizar el usuario: " + e.getMessage(), e.getErrorCode());
        } finally {
            if (conn != null) {
                db.cerrarConexion();
            }
        }
    }

    @Override
    public boolean deleteUserById(String id) {
        Connection conn = null;
        try {
            conn = db.establecerConexion();
            String sql = "DELETE FROM users WHERE id = ?";
            PreparedStatement stmt = conn.prepareStatement(sql);
            stmt.setInt(1, Integer.parseInt(id));

            int rowsAffected = stmt.executeUpdate();
            return rowsAffected > 0;
        } catch (SQLException e) {
            throw new MyException("Error al eliminar el usuario: " + e.getMessage(), e.getErrorCode());
        } finally {
            if (conn != null) {
                db.cerrarConexion();
            }
        }
    }

    @Override
    public List<String[]> getAtrUsers(String[] atributos, String atrs) {
        Connection conn = null;
        List<String[]> resultList = new ArrayList<>();

        try {
            conn = db.establecerConexion();
            String sql = "SELECT " + atrs + " FROM users";
            PreparedStatement stmt = conn.prepareStatement(sql);

            ResultSet rs = stmt.executeQuery();
            while (rs.next()) {
                String[] valores = new String[atributos.length];
                for (int i = 0; i < atributos.length; i++) {
                    valores[i] = rs.getString(atributos[i]);
                }
                resultList.add(valores);
            }
        } catch (SQLException e) {
            System.err.println("Error al obtener usuarios de la base de datos (Código de error: " + e.getErrorCode() + ")");
        } finally {
            if (conn != null) {
                db.cerrarConexion();
            }
        }

        return resultList;
    }
}
