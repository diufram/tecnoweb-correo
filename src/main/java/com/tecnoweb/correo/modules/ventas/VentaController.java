package com.tecnoweb.correo.modules.ventas;

import com.tecnoweb.correo.shared.core.dto.ResponseDTO;

public class VentaController {

    private final VentaService ventaService;

    public VentaController() {
        this.ventaService = new VentaService();
    }

    public ResponseDTO listarVentas() {
        return ventaService.listarVentas();
    }

    public ResponseDTO pedidoCompra(String[][] data) {
        return ventaService.pedidoCompra(data);
    }
}
