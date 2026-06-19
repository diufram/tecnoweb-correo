package com.tecnoweb.correo.modules.pago;

import com.tecnoweb.correo.modules.auditoria.AuditoriaService;
import com.tecnoweb.correo.modules.ventas.PagoFacilService;
import com.tecnoweb.correo.shared.core.dto.ResponseDTO;
import com.tecnoweb.correo.shared.infra.db.models.Cliente;
import com.tecnoweb.correo.shared.infra.db.models.Cuota;
import com.tecnoweb.correo.shared.infra.email.SMTPService;
import com.tecnoweb.correo.shared.infra.logging.AppLogger;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

public class PagoService {

    private final CuotaRepository cuotaRepository;
    private final PagoFacilService pagoFacilService;
    private final AuditoriaService auditoriaService;
    private final SMTPService smtpService;

    public PagoService() {
        this.cuotaRepository = new CuotaRepository();
        this.pagoFacilService = new PagoFacilService();
        this.auditoriaService = new AuditoriaService();
        this.smtpService = new SMTPService();
    }

    public ResponseDTO obtenerMontoCuota(String[][] data) {
        try {
            Long cuotaId = parseLong(getValue(data, "cuota_id"));
            if (cuotaId == null) {
                return new ResponseDTO("Pago de cuota", null, "cuota_id es obligatorio");
            }

            Cuota cuota = cuotaRepository.obtenerMontoCuota(cuotaId);
            if (cuota == null) {
                return new ResponseDTO("Pago de cuota", null, "No se encontro la cuota con ID: " + cuotaId);
            }

            if (!"PENDIENTE".equalsIgnoreCase(cuota.getEstadoCuota())) {
                return new ResponseDTO("Pago de cuota", null, "La cuota con ID: " + cuotaId + " no esta PENDIENTE (Estado actual: " + cuota.getEstadoCuota() + ")");
            }

            Cliente cliente = cuota.getPlanPago().getVenta().getCliente();
            Double total = cuota.getMonto();
            String concepto = "Pago de cuota nro " + cuota.getNroCuota() + " de plan de pago " + cuota.getPlanPago().getId();

            PagoFacilService.PagoData pagoData = pagoFacilService.generarQr(
                    total,
                    concepto,
                    cliente.getName(),
                    cliente.getCiNit(),
                    cliente.getTelefono(),
                    cliente.getEmail(),
                    String.valueOf(cliente.getId()),
                    null
            );

            // Actualizar la cuota con el transaction_id generado
            cuota.setIdTransaccionPagoFacil(pagoData.getIdTransaccion());
            cuotaRepository.guardar(cuota);

            // Registrar acción en auditoría
            String datosAuditoria = "Pago Cuota ID: " + cuota.getId() + ", PlanPago ID: " + cuota.getPlanPago().getId() + ", NroCuota: " + cuota.getNroCuota() + ", Monto: " + total + ", Transaccion PagoFacil: " + pagoData.getIdTransaccion();
            auditoriaService.registrarAccion("SOLICITUD_PAGO_CUOTA", datosAuditoria, cliente.getEmail());

            // Devolver respuesta con el QR
            List<String[]> rows = new ArrayList<>();
            rows.add(new String[]{"CUOTA_ID", "PLAN_PAGO_ID", "NRO_CUOTA", "MONTO", "ESTADO", "TRANSACCION"});
            rows.add(new String[]{
                    String.valueOf(cuota.getId()),
                    String.valueOf(cuota.getPlanPago().getId()),
                    String.valueOf(cuota.getNroCuota()),
                    String.valueOf(cuota.getMonto()),
                    cuota.getEstadoCuota(),
                    pagoData.getIdTransaccion()
            });

            ResponseDTO response = new ResponseDTO("Pago de cuota", rows.toArray(new String[0][]), null);
            response.setInlineImageBase64(pagoData.getQrBase64());
            response.setInlineImageContentId("qrPagoFacil");
            return response;

        } catch (Exception e) {
            AppLogger.error("PAGO", "Error al procesar pago: " + e.getMessage());
            return new ResponseDTO("Pago de cuota", null, "Error al procesar pago: " + e.getMessage());
        }
    }

    /**
     * Procesa el callback de PagoFácil: busca la cuota por PedidoID,
     * la marca como COMPLETADO y evalúa si el plan de pago también debe cerrarse.
     *
     * @param payload El body del callback de PagoFácil.
     * @return CallbackResultado con el estado del procesamiento.
     */
    public CallbackResultado procesarCallback(Map<String, Object> payload) {
        String transactionId = extractTransactionId(payload);

        if (transactionId == null || transactionId.isBlank()) {
            AppLogger.error("CALLBACK", "El callback no contiene un PedidoID reconocido.");
            return CallbackResultado.error("No se encontro el campo PedidoID en el callback");
        }

        Cuota cuota = cuotaRepository.buscarPorTransaccion(transactionId);

        if (cuota == null) {
            AppLogger.warning("CALLBACK", "No se encontro ninguna cuota con PedidoID: " + transactionId);
            return CallbackResultado.ignorado("No se encontro cuota con PedidoID: " + transactionId, transactionId);
        }

        if ("COMPLETADO".equalsIgnoreCase(cuota.getEstadoCuota())) {
            AppLogger.warning("CALLBACK", "La cuota ID " + cuota.getId() + " ya estaba COMPLETADO. PedidoID: " + transactionId);
            return CallbackResultado.yaProcesado(cuota.getId(), transactionId);
        }

        String tipoPlan = cuota.getPlanPago().getTipoPago();
        Long planId = cuota.getPlanPago().getId();
        Long cuotaId = cuota.getId();

        boolean planCompletado = cuotaRepository.completarCuotaYEvaluarPlan(cuotaId);

        if (planCompletado) {
            AppLogger.success("CALLBACK",
                "Cuota ID " + cuotaId + " COMPLETADO. Plan (" + tipoPlan + ") ID " + planId + " marcado como COMPLETADO. PedidoID: " + transactionId);
        } else {
            AppLogger.success("CALLBACK",
                "Cuota ID " + cuotaId + " COMPLETADO. Plan CREDITO ID " + planId + " aun tiene cuotas pendientes. PedidoID: " + transactionId);
        }

        // Enviar correo de confirmacion al cliente
        try {
            String emailCliente = cuota.getPlanPago().getVenta().getCliente().getEmail();
            smtpService.mensajePagoCuotaConfirmado(
                    emailCliente,
                    cuotaId,
                    cuota.getNroCuota(),
                    cuota.getMonto(),
                    cuota.getPlanPago().getVenta().getId(),
                    planId,
                    tipoPlan,
                    planCompletado
            );
            AppLogger.info("CALLBACK", "Correo de confirmacion enviado a: " + emailCliente);
        } catch (Exception e) {
            AppLogger.error("CALLBACK", "No se pudo enviar correo de confirmacion: " + e.getMessage());
        }

        return CallbackResultado.exito(cuotaId, planId, tipoPlan, planCompletado, transactionId);
    }

    private String extractTransactionId(Map<String, Object> payload) {
        if (payload == null) {
            return null;
        }
        // PedidoID es el campo oficial de PagoFácil
        for (String key : new String[]{"PedidoID", "pedidoId", "paymentNumber", "transactionId", "idTransaccion"}) {
            Object val = payload.get(key);
            if (val != null && !val.toString().isBlank()) {
                return val.toString();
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

    // -------------------------------------------------------------------------
    // Clase resultado del procesamiento del callback
    // -------------------------------------------------------------------------

    public static class CallbackResultado {

        public enum Tipo { EXITO, YA_PROCESADO, IGNORADO, ERROR }

        private final Tipo tipo;
        private final String mensaje;
        private final Long cuotaId;
        private final Long planPagoId;
        private final String tipoPlan;
        private final boolean planCompletado;
        private final String transactionId;

        private CallbackResultado(Tipo tipo, String mensaje, Long cuotaId, Long planPagoId, String tipoPlan, boolean planCompletado, String transactionId) {
            this.tipo = tipo;
            this.mensaje = mensaje;
            this.cuotaId = cuotaId;
            this.planPagoId = planPagoId;
            this.tipoPlan = tipoPlan;
            this.planCompletado = planCompletado;
            this.transactionId = transactionId;
        }

        public static CallbackResultado exito(Long cuotaId, Long planPagoId, String tipoPlan, boolean planCompletado, String transactionId) {
            String msg = planCompletado
                    ? "Cuota y plan de pago completados"
                    : "Cuota completada. Aun quedan cuotas pendientes en el plan de credito";
            return new CallbackResultado(Tipo.EXITO, msg, cuotaId, planPagoId, tipoPlan, planCompletado, transactionId);
        }

        public static CallbackResultado yaProcesado(Long cuotaId, String transactionId) {
            return new CallbackResultado(Tipo.YA_PROCESADO, "La cuota ya habia sido procesada anteriormente", cuotaId, null, null, false, transactionId);
        }

        public static CallbackResultado ignorado(String mensaje, String transactionId) {
            return new CallbackResultado(Tipo.IGNORADO, mensaje, null, null, null, false, transactionId);
        }

        public static CallbackResultado error(String mensaje) {
            return new CallbackResultado(Tipo.ERROR, mensaje, null, null, null, false, null);
        }

        public Tipo getTipo() { return tipo; }
        public String getMensaje() { return mensaje; }
        public Long getCuotaId() { return cuotaId; }
        public Long getPlanPagoId() { return planPagoId; }
        public String getTipoPlan() { return tipoPlan; }
        public boolean isPlanCompletado() { return planCompletado; }
        public String getTransactionId() { return transactionId; }
    }
}
