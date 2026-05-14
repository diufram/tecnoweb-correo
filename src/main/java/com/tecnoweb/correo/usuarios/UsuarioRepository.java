package com.tecnoweb.correo.usuarios;

import java.util.List;

public interface UsuarioRepository {

    List<UsuarioDTO> getAllUsuarios();

    List<String[]> getAtrUsuarios(String[] atributos, String atrs);

    UsuarioDTO findUsuario(String id);

    UsuarioDTO createUsuario(String nombres, String apellidos, String email, String password);

    UsuarioDTO updateUsuario(UsuarioDTO usuario);

    boolean deleteUsuarioById(String id);
}
