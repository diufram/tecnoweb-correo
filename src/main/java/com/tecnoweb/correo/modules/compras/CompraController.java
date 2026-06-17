package com.tecnoweb.correo.modules.compras;

import com.tecnoweb.correo.shared.core.dto.ResponseDTO;

public class CompraController {

    private final CompraService compraService;

    public CompraController() {
        this.compraService = new CompraService();
    }

    public ResponseDTO enviarSolicitud(String[][] data, String emailPropietario) {
        return compraService.enviarSolicitudCompra(data, emailPropietario);
    }

    public ResponseDTO enviarContraOferta(String[][] data, String emailProveedor) {
        return compraService.enviarContraOferta(data, emailProveedor);
    }

    public ResponseDTO aprobarSolicitud(String[][] data, String emailProveedor) {
        return compraService.aprobarSolicitud(data, emailProveedor);
    }

    public ResponseDTO rechazarSolicitud(String[][] data, String emailProveedor) {
        return compraService.rechazarSolicitud(data, emailProveedor);
    }
}
