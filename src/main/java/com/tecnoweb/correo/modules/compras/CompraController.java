package com.tecnoweb.correo.modules.compras;

import com.tecnoweb.correo.shared.infra.email.MailCredentials;

public class CompraController {

    private final CompraService compraService;

    public CompraController() {
        this.compraService = new CompraService();
    }

    public void enviarSolicitud(String[][] data, String email, MailCredentials credentials) {
        compraService.enviarSolicitudCompra(data, email, credentials);
    }

    public void enviarContraOferta(String[][] data, String email, MailCredentials credentials) {
        compraService.enviarContraOferta(data, email, credentials);
    }

    public void aprobarSolicitud(String[][] data, String email, MailCredentials credentials) {
        compraService.aprobarSolicitud(data, email, credentials);
    }

    public void rechazarSolicitud(String[][] data, String email, MailCredentials credentials) {
        compraService.rechazarSolicitud(data, email, credentials);
    }
}
