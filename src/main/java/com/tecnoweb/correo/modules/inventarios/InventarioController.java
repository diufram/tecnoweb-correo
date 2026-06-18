package com.tecnoweb.correo.modules.inventarios;

import com.tecnoweb.correo.shared.infra.email.MailCredentials;

public class InventarioController {

    private final InventarioService inventarioService;

    public InventarioController() {
        this.inventarioService = new InventarioService();
    }

    public void getComprasPendientes(String email, MailCredentials credentials) {
        inventarioService.getComprasPendientes(email, credentials);
    }
}
