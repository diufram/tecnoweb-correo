package com.tecnoweb.correo.modules.proveedores;

import com.tecnoweb.correo.shared.infra.email.MailCredentials;

public class ProveedorController {

    private final ProveedorService proveedorService;

    public ProveedorController() {
        this.proveedorService = new ProveedorService();
    }

    public void listarProveedores(String email, MailCredentials credentials) {
        proveedorService.listarProveedores(email, credentials);
    }
}
