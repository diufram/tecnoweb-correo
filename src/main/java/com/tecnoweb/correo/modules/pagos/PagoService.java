package com.tecnoweb.correo.modules.pagos;

import com.tecnoweb.correo.modules.auditoria.AuditoriaService;
import com.tecnoweb.correo.modules.ventas.PagoFacilService;
import com.tecnoweb.correo.shared.core.dto.ResponseDTO;
import com.tecnoweb.correo.shared.infra.db.models.Cliente;
import com.tecnoweb.correo.shared.infra.db.models.Cuota;
import com.tecnoweb.correo.shared.infra.db.models.PlanPago;
import com.tecnoweb.correo.shared.infra.db.models.Venta;

public class PagoService {

    private final PagoRepository pagoRepository;
    private final PagoFacilService pagoFacilService;
    private final AuditoriaService auditoriaService;

    public PagoService() {
        this.pagoRepository = new PagoRepository();
        this.pagoFacilService = new PagoFacilService();
        this.auditoriaService = new AuditoriaService();
    }

    public ResponseDTO generarQrCuota(String[][] data) {
        Long ventaId = parseLong(getValue(data, "venta_id"));
        if (ventaId == null) {
            return new ResponseDTO("Pago de cuota", null, "venta_id es obligatorio");
        }

        try {
            Cuota cuota = pagoRepository.findProximaCuotaPendiente(ventaId);
            if (cuota == null) {
                if (!pagoRepository.existeVenta(ventaId)) {
                    return new ResponseDTO("Pago de cuota", null, "Venta no encontrada");
                }
                return new ResponseDTO("Pago de cuota", null, "La venta no tiene cuotas pendientes");
            }

            PlanPago plan = cuota.getPlanPago();
            Venta venta = plan.getVenta();
            Cliente cliente = venta.getCliente();
            String paymentNumber = PagoFacilService.generarPaymentNumber();
            String concepto = "Pago cuota " + cuota.getNroCuota() + " venta " + venta.getId();

            PagoFacilService.PagoData pagoData = pagoFacilService.generarQr(
                    cuota.getMonto(),
                    concepto,
                    cliente.getName(),
                    cliente.getCiNit(),
                    cliente.getTelefono(),
                    cliente.getEmail(),
                    String.valueOf(cliente.getId()),
                    paymentNumber
            );

            pagoRepository.registrarPaymentNumber(cuota.getId(), pagoData.getPaymentNumber());
            auditoriaService.registrarAccion("GENERAR_QR_CUOTA", resumenPago(venta, cuota, pagoData.getPaymentNumber()), cliente);

            ResponseDTO response = new ResponseDTO("Pago de cuota", pagoToResponse(venta, cuota, cliente, plan, pagoData), null);
            response.setInlineImageBase64(pagoData.getQrBase64());
            response.setInlineImageContentId("qrPagoFacil");
            return response;
        } catch (Exception e) {
            return new ResponseDTO("Pago de cuota", null, "Error al generar QR de cuota: " + e.getMessage());
        }
    }

    private static String[][] pagoToResponse(Venta venta, Cuota cuota, Cliente cliente, PlanPago plan, PagoFacilService.PagoData pagoData) {
        return new String[][]{
                {"ID", "ESTADO", "FECHA", "CLIENTE", "PRODUCTO", "CANTIDAD", "TOTAL", "TIPO_PAGO", "CUOTAS", "CUOTA", "PAYMENT_NUMBER", "TRANSACCION"},
                {
                        String.valueOf(venta.getId()),
                        safe(venta.getEstadoVenta()),
                        String.valueOf(venta.getFecha()),
                        safe(cliente.getName()),
                        "Cuota " + cuota.getNroCuota(),
                        "1",
                        formatMoney(cuota.getMonto()),
                        safe(plan.getTipoPago()),
                        String.valueOf(plan.getCuotas().size()),
                        String.valueOf(cuota.getNroCuota()),
                        safe(pagoData.getPaymentNumber()),
                        safe(pagoData.getIdTransaccion())
                }
        };
    }

    private static String resumenPago(Venta venta, Cuota cuota, String paymentNumber) {
        return "Venta ID: " + venta.getId()
                + ", cuota: " + cuota.getNroCuota()
                + ", monto: " + formatMoney(cuota.getMonto())
                + ", paymentNumber: " + paymentNumber;
    }

    private static String getValue(String[][] data, String key) {
        if (data == null) {
            return null;
        }
        for (String[] pair : data) {
            if (pair != null && pair.length >= 2 && key.equalsIgnoreCase(pair[0])) {
                return pair[1];
            }
        }
        return null;
    }

    private static Long parseLong(String value) {
        try {
            return value == null || value.isBlank() ? null : Long.parseLong(value);
        } catch (NumberFormatException e) {
            return null;
        }
    }

    private static String safe(String value) {
        return value == null ? "" : value;
    }

    private static String formatMoney(Double value) {
        return String.format("%.2f", value == null ? 0.0 : value);
    }
}
