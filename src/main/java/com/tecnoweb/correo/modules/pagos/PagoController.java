package com.tecnoweb.correo.modules.pagos;

import com.tecnoweb.correo.shared.core.dto.ResponseDTO;

public class PagoController {

    private final PagoService pagoService;

    public PagoController() {
        this.pagoService = new PagoService();
    }

    public ResponseDTO generarQrCuota(String[][] data) {
        return pagoService.generarQrCuota(data);
    }
}
