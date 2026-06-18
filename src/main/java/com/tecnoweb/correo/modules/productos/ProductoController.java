package com.tecnoweb.correo.modules.productos;

import com.tecnoweb.correo.shared.infra.email.MailCredentials;

public class ProductoController {

    private final ProductoService productoService;

    public ProductoController() {
        this.productoService = new ProductoService();
    }

    public void crear(String[][] data, String email, MailCredentials credentials) {
        productoService.crear(data, email, credentials);
    }

    public void modificar(Long id, String[][] data, String email, MailCredentials credentials) {
        productoService.modificar(id, data, email, credentials);
    }

    public void desactivar(Long id, String email, MailCredentials credentials) {
        productoService.desactivar(id, email, credentials);
    }

    public void listarProductos(String email, MailCredentials credentials) {
        productoService.listarProductos(email, credentials);
    }
}
