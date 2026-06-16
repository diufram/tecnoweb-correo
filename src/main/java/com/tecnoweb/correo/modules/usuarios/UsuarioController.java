package com.tecnoweb.correo.modules.usuarios;

import com.tecnoweb.correo.shared.core.dto.ResponseDTO;

public class UsuarioController {

    private final UsuarioService usuarioService;

    public UsuarioController() {
        this.usuarioService = new UsuarioService();
    }

    public ResponseDTO crear(String[][] data) {
        return usuarioService.crear(data);
    }
}
