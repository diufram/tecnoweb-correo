package com.tecnoweb.correo.usuarios;

import com.tecnoweb.correo.client.ClientDB;
import com.tecnoweb.correo.help.MyException;


import java.sql.*;
import java.util.ArrayList;
import java.util.List;

public class UsuarioRepositoryImpl implements UsuarioRepository {

    private ClientDB db;

    public UsuarioRepositoryImpl() {
        this.db = new ClientDB();
    }

    @Override
    public List<UsuarioDTO> getAllUsuarios() {
        Connection conn = null;
        List<UsuarioDTO> usuarios = new ArrayList<>();

        try {
            conn = db.establecerConexion();
            String sql = "SELECT * FROM usuarios";
            PreparedStatement stmt = conn.prepareStatement(sql);

            ResultSet rs = stmt.executeQuery();
            while (rs.next()) {
                UsuarioDTO usuario = new UsuarioDTO();
                usuario.setId(rs.getString("id"));
                usuario.setNombres(rs.getString("nombres"));
                usuario.setApellidos(rs.getString("apellidos"));
                usuario.setEmail(rs.getString("email"));
                usuario.setPassword(rs.getString("password"));
                usuarios.add(usuario);
            }
        } catch (SQLException e) {
            throw new MyException("Error al obtener usuarios de la base de datos", e.getErrorCode());
        } finally {
            if (conn != null) {
                db.cerrarConexion();
            }
        }

        return usuarios;
    }

    @Override
    public UsuarioDTO findUsuario(String id) {
        Connection conn = null;
        UsuarioDTO usuario = null;

        try {
            conn = db.establecerConexion();
            String sql = "SELECT * FROM usuarios WHERE id = ?";
            PreparedStatement stmt = conn.prepareStatement(sql);
            stmt.setInt(1, Integer.parseInt(id));

            ResultSet rs = stmt.executeQuery();
            if (rs.next()) {
                usuario = new UsuarioDTO();
                usuario.setId(rs.getString("id"));
                usuario.setNombres(rs.getString("nombres"));
                usuario.setApellidos(rs.getString("apellidos"));
                usuario.setEmail(rs.getString("email"));
                usuario.setPassword(rs.getString("password"));
            } else {
                throw new MyException("Usuario no encontrado con ID: " + id, 0);
            }
        } catch (SQLException e) {
            throw new MyException("Error al buscar el usuario: " + e.getMessage(), e.getErrorCode());
        } finally {
            if (conn != null) {
                db.cerrarConexion();
            }
        }

        return usuario;
    }

    @Override
    public UsuarioDTO createUsuario(String nombres, String apellidos, String email, String password) {
        Connection conn = null;

        try {
            conn = db.establecerConexion();
            String sql = "INSERT INTO usuarios (nombres, apellidos, email, password) VALUES (?, ?, ?, ?)";
            PreparedStatement stmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS);
            stmt.setString(1, nombres);
            stmt.setString(2, apellidos);
            stmt.setString(3, email);
            stmt.setString(4, password);

            int rowsAffected = stmt.executeUpdate();
            if (rowsAffected == 0) {
                throw new MyException("No se pudo crear el usuario", 0);
            }

            ResultSet rs = stmt.getGeneratedKeys();
            if (rs.next()) {
                String id = rs.getString(1);
                return findUsuario(id);
            } else {
                throw new MyException("No se pudo obtener el ID del nuevo usuario", 0);
            }
        } catch (SQLException e) {
            throw new MyException("Error al crear el usuario: " + e.getMessage(), e.getErrorCode());
        } finally {
            if (conn != null) {
                db.cerrarConexion();
            }
        }
    }

    @Override
    public UsuarioDTO updateUsuario(UsuarioDTO usuario) {
        Connection conn = null;

        try {
            conn = db.establecerConexion();
            String sql = "UPDATE usuarios SET nombres = ?, apellidos = ?, email = ?, password = ? WHERE id = ?";
            PreparedStatement stmt = conn.prepareStatement(sql);

            stmt.setString(1, usuario.getNombres());
            stmt.setString(2, usuario.getApellidos());
            stmt.setString(3, usuario.getEmail());
            stmt.setString(4, usuario.getPassword());
            stmt.setInt(5, Integer.parseInt(usuario.getId()));

            int rowsAffected = stmt.executeUpdate();
            if (rowsAffected > 0) {
                return findUsuario(usuario.getId());
            } else {
                throw new MyException("Usuario no encontrado con ID: " + usuario.getId(), 0);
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
    public boolean deleteUsuarioById(String id) {
        Connection conn = null;

        try {
            conn = db.establecerConexion();
            String sql = "DELETE FROM usuarios WHERE id = ?";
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
    public List<String[]> getAtrUsuarios(String[] atributos, String atrs) {
        Connection conn = null;
        List<String[]> resultList = new ArrayList<>();

        try {
            conn = db.establecerConexion();
            String sql = "SELECT " + atrs + " FROM usuarios";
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
            System.err.println("Error al obtener atributos de usuarios: " + e.getMessage());
        } finally {
            if (conn != null) {
                db.cerrarConexion();
            }
        }

        return resultList;
    }
}
