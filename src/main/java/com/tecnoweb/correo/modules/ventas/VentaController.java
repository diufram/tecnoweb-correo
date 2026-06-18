package com.tecnoweb.correo.modules.ventas;

import com.tecnoweb.correo.shared.core.dto.ResponseDTO;

public class VentaController {

    private final VentaService ventaService;

    public VentaController() {
        this.ventaService = new VentaService();
    }

    public ResponseDTO pedidoCompra(String[][] data, String emailCliente) {
        return ventaService.pedidoCompra(data, emailCliente);
    }
}
