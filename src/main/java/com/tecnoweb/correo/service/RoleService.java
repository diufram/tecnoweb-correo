package com.tecnoweb.correo.service;

import com.tecnoweb.correo.dato.ResponseDTO;
import com.tecnoweb.correo.roles.RoleDTO;
import com.tecnoweb.correo.roles.RoleRepositoryImpl;

import java.util.List;

public class RoleService {

    private final RoleRepositoryImpl roleRepository;

    public RoleService() {
        this.roleRepository = new RoleRepositoryImpl();
    }

    public ResponseDTO all() {
        List<RoleDTO> roles = null;
        String error = null;

        try {
            roles = roleRepository.getAllRoles();
        } catch (Exception e) {
            error = "Error al obtener los roles: " + e.getMessage();
        }

        String title = "Lista de Roles";
        String[][] data = null;

        if (roles != null) {
            data = new String[roles.size() + 1][3];
            data[0] = new String[] {
                "ID", "NOMBRE", "DESCRIPCION"
            };

            for (int i = 0; i < roles.size(); i++) {
                RoleDTO r = roles.get(i);
                data[i + 1][0] = r.getId();
                data[i + 1][1] = r.getNombre();
                data[i + 1][2] = r.getDescripcion();
            }
        }

        return new ResponseDTO(title, data, error);
    }

    public ResponseDTO listAtr(String[] atributos, String atrs) {
        List<String[]> roles = null;
        String error = null;

        try {
            roles = roleRepository.getAtrRoles(atributos, atrs);
        } catch (Exception e) {
            error = "Error al obtener los roles: " + e.getMessage();
        }

        String title = "Lista de Roles por Atributo";
        String[][] data = null;

        if (roles != null) {
            data = new String[roles.size() + 1][atributos.length];
            for (int i = 0; i < atributos.length; i++) {
                data[0][i] = atributos[i].toUpperCase();
            }

            for (int i = 0; i < roles.size(); i++) {
                String[] row = roles.get(i);
                System.arraycopy(row, 0, data[i + 1], 0, row.length);
            }
        }

        return new ResponseDTO(title, data, error);
    }

    public ResponseDTO find(String[][] atributosValor) {
        RoleDTO role = new RoleDTO();
        String error = null;

        for (String[] atrVal : atributosValor) {
            role.setAttribute(atrVal[0], atrVal[1]);
        }

        if (!role.isValidId()) {
            error = "Error de validación: ID inválido";
            return new ResponseDTO("Buscar rol", null, error);
        }

        try {
            role = roleRepository.findRole(role.getId());
        } catch (Exception e) {
            error = "Error al buscar rol: " + e.getMessage();
            role = null;
        }

        return new ResponseDTO("Mostrar rol", role != null ? role.RoleToMatriz() : null, error);
    }

    public ResponseDTO create(String[][] atributosValor) {
        RoleDTO role = new RoleDTO();
        String error = null;

        for (String[] atrVal : atributosValor) {
            role.setAttribute(atrVal[0], atrVal[1]);
        }

        try {
            if (role.isValidCreate()) {
                role = roleRepository.createRole(role.getNombre(), role.getDescripcion());
            } else {
                error = "Datos inválidos para crear rol";
            }
        } catch (Exception e) {
            error = "Error al crear rol: " + e.getMessage();
        }

        return new ResponseDTO("Crear rol", role.RoleToMatriz(), error);
    }

    public ResponseDTO update(String[][] atributosValor) {
        String error = null;
        RoleDTO roleRequest = new RoleDTO();

        for (String[] atrVal : atributosValor) {
            roleRequest.setAttribute(atrVal[0], atrVal[1]);
        }

        if (!roleRequest.isValidUpdate()) {
            error = "Error de validación para actualización";
            return new ResponseDTO("Actualizar rol", null, error);
        }

        try {
            RoleDTO role = roleRepository.findRole(roleRequest.getId());
            if (role == null) {
                error = "Rol no encontrado";
                return new ResponseDTO("Actualizar rol", null, error);
            }

            if (roleRequest.getNombre() != null) role.setNombre(roleRequest.getNombre());
            if (roleRequest.getDescripcion() != null) role.setDescripcion(roleRequest.getDescripcion());

            role = roleRepository.updateRole(role);
            return new ResponseDTO("Actualizar rol", role.RoleToMatriz(), error);

        } catch (Exception e) {
            error = "Error al actualizar rol: " + e.getMessage();
            return new ResponseDTO("Actualizar rol", null, error);
        }
    }

    public ResponseDTO delete(String[][] atributosValor) {
        String error = null;
        RoleDTO role = new RoleDTO();

        for (String[] atrVal : atributosValor) {
            role.setAttribute(atrVal[0], atrVal[1]);
        }

        if (!role.isValidId()) {
            error = "Error de validación: ID inválido";
            return new ResponseDTO("Eliminar rol", null, error);
        }

        try {
            boolean deleted = roleRepository.deleteRoleById(role.getId());
            if (!deleted) {
                error = "No se pudo eliminar el rol";
            }
        } catch (Exception e) {
            error = "Error al eliminar rol: " + e.getMessage();
        }

        return new ResponseDTO("Eliminar rol", null, error);
    }
}
