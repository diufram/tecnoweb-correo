package com.tecnoweb.correo.modules.compras;

import com.tecnoweb.correo.shared.core.dto.ResponseDTO;

public class CompraController {

    private final CompraService compraService;

    public CompraController() {
        this.compraService = new CompraService();
    }

    public ResponseDTO listarCompras(String[][] data) {
        return compraService.listarCompras(data);
    }

    public ResponseDTO enviarSolicitud(String[][] data) {
        return compraService.enviarSolicitudCompra(data);
    }

    public ResponseDTO enviarContraOferta(String[][] data) {
        return compraService.enviarContraOferta(data);
    }

    public ResponseDTO aprobarSolicitud(String[][] data) {
        return compraService.aprobarSolicitud(data);
    }

    public ResponseDTO rechazarSolicitud(String[][] data) {
        return compraService.rechazarSolicitud(data);
    }
}
