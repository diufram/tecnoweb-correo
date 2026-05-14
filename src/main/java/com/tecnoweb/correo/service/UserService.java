/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.tecnoweb.correo.service;

import com.tecnoweb.correo.dato.ResponseDTO;
import com.tecnoweb.correo.dato.User.dto.UserDTO;
import com.tecnoweb.correo.dato.User.UserRepositoryImpl;

import java.util.List;

/**
 *
 * @author USER
 */

public class UserService {

    private final UserRepositoryImpl userRepository;

    public UserService() {
        this.userRepository = new UserRepositoryImpl();
    }

    public ResponseDTO all() {
        List<UserDTO> users = null;
        String error = null;
        try {
            users = userRepository.getAllUsers();
        } catch (Exception e) {
            error = "Error al obtener los usuarios: " + e.getMessage();
        }

        String title = "Lista de Usuarios";
        String[][] data = null;

        if (users != null) {
            data = new String[users.size() + 1][8];
            // Encabezados
            data[0] = new String[] {
                "ID", "CI", "NOMBRES", "APELLIDOS", "EMAIL", "PASSWORD", "ESTADO", "ROL_ID"
            };

            // Datos
            for (int i = 0; i < users.size(); i++) {
                UserDTO u = users.get(i);
                data[i + 1][0] = u.getId();
                data[i + 1][1] = u.getCi();
                data[i + 1][2] = u.getNombres();
                data[i + 1][3] = u.getApellidos();
                data[i + 1][4] = u.getEmail();
                data[i + 1][5] = u.getPassword();
                data[i + 1][6] = String.valueOf(u.getEstado());
                data[i + 1][7] = String.valueOf(u.getRol_id());
            }
        }

        return new ResponseDTO(title, data, error);
    }

    public ResponseDTO listAtr(String[] atributos, String atrs) {
        List<String[]> users = null;
        String error = null;
        try {
            users = userRepository.getAtrUsers(atributos, atrs);
        } catch (Exception e) {
            error = "Error al obtener los usuarios: " + e.getMessage();
        }

        String title = "Lista de Usuarios por Atributo";
        String[][] data = null;

        if (users != null) {
            data = new String[users.size() + 1][atributos.length];
            // Encabezados
            for (int i = 0; i < atributos.length; i++) {
                data[0][i] = atributos[i].toUpperCase();
            }
            // Datos
            for (int i = 0; i < users.size(); i++) {
                String[] row = users.get(i);
                System.arraycopy(row, 0, data[i + 1], 0, row.length);
            }
        }

        return new ResponseDTO(title, data, error);
    }

    public ResponseDTO find(String[][] atributosValor) {
        UserDTO user = new UserDTO();
        String error = null;

        for (String[] atrVal : atributosValor) {
            user.setAttribute(atrVal[0], atrVal[1]);
        }

        if (!user.isValidId()) {
            error = "Error de validación: ID inválido";
            return new ResponseDTO("Buscar usuario", null, error);
        }

        try {
            user = userRepository.findUser(user.getId());
        } catch (Exception e) {
            error = "Error al buscar usuario: " + e.getMessage();
            user = null;
        }

        return new ResponseDTO("Mostrar usuario", user != null ? user.UserToMatriz() : null, error);
    }

    public ResponseDTO create(String[][] atributosValor) {
        UserDTO user = new UserDTO();
        String error = null;

        for (String[] atrVal : atributosValor) {
            user.setAttribute(atrVal[0], atrVal[1]);
        }

        try {
            if (user.isValidCreate()) {
                user = userRepository.createUser(
                    user.getCi(), user.getNombres(), user.getApellidos(),
                    user.getEmail(), user.getPassword(), user.getRol_id()
                );
            } else {
                error = "Datos inválidos para crear usuario";
            }
        } catch (Exception e) {
            error = "Error al crear usuario: " + e.getMessage();
        }

        return new ResponseDTO("Crear usuario", user.UserToMatriz(), error);
    }

    public ResponseDTO update(String[][] atributosValor) {
        String error = null;
        UserDTO userRequest = new UserDTO();

        for (String[] atrVal : atributosValor) {
            userRequest.setAttribute(atrVal[0], atrVal[1]);
        }

        if (!userRequest.isValidUpdate()) {
            error = "Error de validación para actualización";
            return new ResponseDTO("Actualizar usuario", null, error);
        }

        try {
            UserDTO user = userRepository.findUser(userRequest.getId());
            if (user == null) {
                error = "Usuario no encontrado";
                return new ResponseDTO("Actualizar usuario", null, error);
            }

            // Actualiza solo si no es null en la solicitud
            if (userRequest.getCi() != null) user.setCi(userRequest.getCi());
            if (userRequest.getNombres() != null) user.setNombres(userRequest.getNombres());
            if (userRequest.getApellidos() != null) user.setApellidos(userRequest.getApellidos());
            if (userRequest.getEmail() != null) user.setEmail(userRequest.getEmail());
            if (userRequest.getPassword() != null) user.setPassword(userRequest.getPassword());
            if (userRequest.getEstado() != null) user.setEstado(userRequest.getEstado());
            if (userRequest.getRol_id() != 0) user.setRol_id(userRequest.getRol_id());

            user = userRepository.updateUser(user);
            return new ResponseDTO("Actualizar usuario", user.UserToMatriz(), error);

        } catch (Exception e) {
            error = "Error al actualizar usuario: " + e.getMessage();
            return new ResponseDTO("Actualizar usuario", null, error);
        }
    }

    public ResponseDTO delete(String[][] atributosValor) {
        String error = null;
        UserDTO user = new UserDTO();

        for (String[] atrVal : atributosValor) {
            user.setAttribute(atrVal[0], atrVal[1]);
        }

        if (!user.isValidId()) {
            error = "Error de validación: ID inválido";
            return new ResponseDTO("Eliminar usuario", null, error);
        }

        try {
            boolean deleted = userRepository.deleteUserById(user.getId());
            if (!deleted) {
                error = "No se pudo eliminar el usuario";
            }
        } catch (Exception e) {
            error = "Error al eliminar usuario: " + e.getMessage();
        }

        return new ResponseDTO("Eliminar usuario", null, error);
    }
}
