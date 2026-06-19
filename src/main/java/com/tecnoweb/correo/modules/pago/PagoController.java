package com.tecnoweb.correo.modules.pago;

import com.tecnoweb.correo.shared.core.dto.ResponseDTO;

public class PagoController {

    private final PagoService pagoService;

    public PagoController() {
        this.pagoService = new PagoService();
    }

    public ResponseDTO obtenerMontoCuota(String[][] data) {
        return pagoService.obtenerMontoCuota(data);
    }
}
