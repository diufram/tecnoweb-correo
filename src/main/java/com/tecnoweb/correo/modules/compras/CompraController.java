package com.tecnoweb.correo.modules.compras;

import com.tecnoweb.correo.shared.core.dto.ResponseDTO;

public class CompraController {

    private final CompraService compraService;

    public CompraController() {
        this.compraService = new CompraService();
    }

    public ResponseDTO enviarSolicitud(String[][] data, String email) {
        return compraService.enviarSolicitudCompra(data, email);
    }

    public ResponseDTO enviarContraOferta(String[][] data, String email) {
        return compraService.enviarContraOferta(data, email);
    }

    public ResponseDTO aprobarSolicitud(String[][] data, String email) {
        return compraService.aprobarSolicitud(data, email);
    }

    public ResponseDTO rechazarSolicitud(String[][] data, String email) {
        return compraService.rechazarSolicitud(data, email);
    }
}
