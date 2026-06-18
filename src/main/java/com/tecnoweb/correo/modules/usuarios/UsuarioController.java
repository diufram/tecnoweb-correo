package com.tecnoweb.correo.modules.usuarios;

import com.tecnoweb.correo.shared.core.dto.ResponseDTO;

public class UsuarioController {

    private final UsuarioService usuarioService;

    public UsuarioController() {
        this.usuarioService = new UsuarioService();
    }

    public ResponseDTO crear(String[][] data, String email) {
        return usuarioService.crear(data, email);
    }

    public ResponseDTO modificar(Long id, String[][] data, String email) {
        return usuarioService.modificar(id, data, email);
    }

    public ResponseDTO desactivar(Long id, String email) {
        return usuarioService.desactivar(id, email);
    }

    public ResponseDTO listarUsuarios(String email) {
        return usuarioService.listarUsuarios(email);
    }
}
