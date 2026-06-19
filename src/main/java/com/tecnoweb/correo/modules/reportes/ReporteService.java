package com.tecnoweb.correo.modules.reportes;

import com.tecnoweb.correo.shared.core.dto.ResponseDTO;
import java.util.List;

public class ReporteService {

    private final ReporteRepository reporteRepository;

    public ReporteService() {
        this.reporteRepository = new ReporteRepository();
    }

    public ResponseDTO reporte(String[][] data) {
        try {
            List<ReporteRepository.ReporteRow> rows = reporteRepository.ejecutarQueryConsolidado(data);
            String[][] formateado = formatearReporte(rows);
            if (formateado.length <= 1) {
                return new ResponseDTO("Reporte", new String[][]{{"MENSAJE"}, {"No hay datos para mostrar"}}, null);
            }
            return new ResponseDTO("Reporte", formateado, null);
        } catch (Exception e) {
            return new ResponseDTO("Reporte", null, "Error al generar reporte: " + e.getMessage());
        }
    }

    public String[][] formatearReporte(List<ReporteRepository.ReporteRow> rows) {
        String[][] resultado = new String[rows.size() + 1][3];
        resultado[0] = new String[]{"CATEGORIA", "DESCRIPCION", "VALOR"};
        for (int i = 0; i < rows.size(); i++) {
            ReporteRepository.ReporteRow row = rows.get(i);
            resultado[i + 1] = new String[]{
                    safe(row.getCategoria()),
                    safe(row.getDescripcion()),
                    safe(row.getTotal())
            };
        }
        return resultado;
    }

    private static String safe(String value) {
        return value == null ? "" : value;
    }
}
