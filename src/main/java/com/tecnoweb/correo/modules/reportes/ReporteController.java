package com.tecnoweb.correo.modules.reportes;

import com.tecnoweb.correo.shared.core.dto.ResponseDTO;

public class ReporteController {

    private final ReporteService reporteService;

    public ReporteController() {
        this.reporteService = new ReporteService();
    }

    public ResponseDTO reporte(String[][] data) {
        return reporteService.reporte(data);
    }
}
