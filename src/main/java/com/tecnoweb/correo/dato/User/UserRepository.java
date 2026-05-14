/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Interface.java to edit this template
 */
package com.tecnoweb.correo.dato.User;

import com.tecnoweb.correo.dato.User.dto.UserDTO;
/*
import com.grupo07sa.dato.ResponseDTO;
import com.grupo07sa.dato.User.dto.AdministradorDTO;
import com.grupo07sa.dato.User.dto.PacienteDTO;
import com.grupo07sa.dato.User.dto.TrabajadorDTO;
*/
import java.util.List;

/**
 *
 * @author USER
 */
public interface UserRepository {

    //USER
    List<UserDTO> getAllUsers();

    List<String[]> getAtrUsers(String[] atributos, String atrs);

    UserDTO createUser(String ci, String nombres, String apellidos, String email, String password, Long rol_id);

    UserDTO findUser(String id);

    UserDTO updateUser(UserDTO user);

    boolean deleteUserById(String id);
}
