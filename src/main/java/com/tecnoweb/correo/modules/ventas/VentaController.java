package com.tecnoweb.correo.modules.ventas;

import com.tecnoweb.correo.shared.infra.email.MailCredentials;

public class VentaController {

    private final VentaService ventaService;

    public VentaController() {
        this.ventaService = new VentaService();
    }

    public void pedidoCompra(String[][] data, String email, MailCredentials credentials) {
        ventaService.pedidoCompra(data, email, credentials);
    }
}
