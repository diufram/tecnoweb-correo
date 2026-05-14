package com.tecnoweb.correo.roles;

import java.sql.SQLException;
import java.util.List;

public interface RoleRepository {

    List<RoleDTO> getAllRoles() throws SQLException;
    
    List<String[]> getAtrRoles(String[] atributos, String atrs);

    RoleDTO findRole(String id) throws SQLException;

    RoleDTO createRole(String nombre, String descripcion) throws SQLException;

    RoleDTO updateRole(RoleDTO role) throws SQLException;

    boolean deleteRoleById(String id) throws SQLException;
}
