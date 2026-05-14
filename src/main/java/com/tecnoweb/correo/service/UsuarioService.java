/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.tecnoweb.correo.service;
import com.tecnoweb.correo.dato.ResponseDTO;
import com.tecnoweb.correo.usuarios.UsuarioDTO;
import java.util.List;

import com.tecnoweb.correo.usuarios.UsuarioRepositoryImpl;

public class UsuarioService {

    private final UsuarioRepositoryImpl usuarioRepository;

    public UsuarioService() {
        this.usuarioRepository = new UsuarioRepositoryImpl();
    }

    public ResponseDTO all() {
        List<UsuarioDTO> usuarios = null;
        String error = null;

        try {
            usuarios = usuarioRepository.getAllUsuarios();
        } catch (Exception e) {
            error = "Error al obtener los usuarios: " + e.getMessage();
        }

        String title = "Lista de Usuarios";
        String[][] data = null;

        if (usuarios != null) {
            data = new String[usuarios.size() + 1][5];
            data[0] = new String[] { "ID", "NOMBRES", "APELLIDOS", "EMAIL", "PASSWORD" };

            for (int i = 0; i < usuarios.size(); i++) {
                UsuarioDTO u = usuarios.get(i);
                data[i + 1][0] = u.getId();
                data[i + 1][1] = u.getNombres();
                data[i + 1][2] = u.getApellidos();
                data[i + 1][3] = u.getEmail();
                data[i + 1][4] = u.getPassword();
            }
        }

        return new ResponseDTO(title, data, error);
    }

    public ResponseDTO listAtr(String[] atributos, String atrs) {
        List<String[]> usuarios = null;
        String error = null;

        try {
            usuarios = usuarioRepository.getAtrUsuarios(atributos, atrs);
        } catch (Exception e) {
            error = "Error al obtener usuarios: " + e.getMessage();
        }

        String title = "Lista de Usuarios por Atributos";
        String[][] data = null;

        if (usuarios != null) {
            data = new String[usuarios.size() + 1][atributos.length];
            for (int i = 0; i < atributos.length; i++) {
                data[0][i] = atributos[i].toUpperCase();
            }

            for (int i = 0; i < usuarios.size(); i++) {
                System.arraycopy(usuarios.get(i), 0, data[i + 1], 0, atributos.length);
            }
        }

        return new ResponseDTO(title, data, error);
    }

    public ResponseDTO find(String[][] atributosValor) {
        UsuarioDTO usuario = new UsuarioDTO();
        String error = null;

        for (String[] atrVal : atributosValor) {
            usuario.setAttribute(atrVal[0], atrVal[1]);
        }

        if (!usuario.isValidId()) {
            error = "ID inválido para búsqueda";
            return new ResponseDTO("Buscar usuario", null, error);
        }

        try {
            usuario = usuarioRepository.findUsuario(usuario.getId());
        } catch (Exception e) {
            error = "Error al buscar usuario: " + e.getMessage();
            usuario = null;
        }

        return new ResponseDTO("Mostrar usuario", usuario != null ? usuario.UsuarioToMatriz() : null, error);
    }

    public ResponseDTO create(String[][] atributosValor) {
        UsuarioDTO usuario = new UsuarioDTO();
        String error = null;

        for (String[] atrVal : atributosValor) {
            usuario.setAttribute(atrVal[0], atrVal[1]);
        }

        try {
            if (usuario.isValidCreate()) {
                usuario = usuarioRepository.createUsuario(
                    usuario.getNombres(),
                    usuario.getApellidos(),
                    usuario.getEmail(),
                    usuario.getPassword()
                );
            } else {
                error = "Datos inválidos para crear usuario";
            }
        } catch (Exception e) {
            error = "Error al crear usuario: " + e.getMessage();
        }

        return new ResponseDTO("Crear usuario", usuario.UsuarioToMatriz(), error);
    }

    public ResponseDTO update(String[][] atributosValor) {
        String error = null;
        UsuarioDTO usuarioRequest = new UsuarioDTO();

        for (String[] atrVal : atributosValor) {
            usuarioRequest.setAttribute(atrVal[0], atrVal[1]);
        }

        if (!usuarioRequest.isValidUpdate()) {
            error = "Error de validación para actualización";
            return new ResponseDTO("Actualizar usuario", null, error);
        }

        try {
            UsuarioDTO usuario = usuarioRepository.findUsuario(usuarioRequest.getId());
            if (usuario == null) {
                error = "Usuario no encontrado";
                return new ResponseDTO("Actualizar usuario", null, error);
            }

            if (usuarioRequest.getNombres() != null) usuario.setNombres(usuarioRequest.getNombres());
            if (usuarioRequest.getApellidos() != null) usuario.setApellidos(usuarioRequest.getApellidos());
            if (usuarioRequest.getEmail() != null) usuario.setEmail(usuarioRequest.getEmail());
            if (usuarioRequest.getPassword() != null) usuario.setPassword(usuarioRequest.getPassword());

            usuario = usuarioRepository.updateUsuario(usuario);
            return new ResponseDTO("Actualizar usuario", usuario.UsuarioToMatriz(), error);

        } catch (Exception e) {
            error = "Error al actualizar usuario: " + e.getMessage();
            return new ResponseDTO("Actualizar usuario", null, error);
        }
    }

    public ResponseDTO delete(String[][] atributosValor) {
        String error = null;
        UsuarioDTO usuario = new UsuarioDTO();

        for (String[] atrVal : atributosValor) {
            usuario.setAttribute(atrVal[0], atrVal[1]);
        }

        if (!usuario.isValidId()) {
            error = "ID inválido para eliminación";
            return new ResponseDTO("Eliminar usuario", null, error);
        }

        try {
            boolean deleted = usuarioRepository.deleteUsuarioById(usuario.getId());
            if (!deleted) {
                error = "No se pudo eliminar el usuario";
            }
        } catch (Exception e) {
            error = "Error al eliminar usuario: " + e.getMessage();
        }

        return new ResponseDTO("Eliminar usuario", null, error);
    }
}

