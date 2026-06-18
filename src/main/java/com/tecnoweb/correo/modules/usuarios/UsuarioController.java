package com.tecnoweb.correo.modules.usuarios;

import com.tecnoweb.correo.shared.infra.email.MailCredentials;

public class UsuarioController {

    private final UsuarioService usuarioService;

    public UsuarioController() {
        this.usuarioService = new UsuarioService();
    }

    public void crear(String[][] data, String email, MailCredentials credentials) {
        usuarioService.crear(data, email, credentials);
    }

    public void modificar(Long id, String[][] data, String email, MailCredentials credentials) {
        usuarioService.modificar(id, data, email, credentials);
    }

    public void desactivar(Long id, String email, MailCredentials credentials) {
        usuarioService.desactivar(id, email, credentials);
    }

    public void listarUsuarios(String email, MailCredentials credentials) {
        usuarioService.listarUsuarios(email, credentials);
    }
}
