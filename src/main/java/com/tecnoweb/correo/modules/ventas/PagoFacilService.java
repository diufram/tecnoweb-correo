package com.tecnoweb.correo.modules.ventas;

import java.time.LocalDateTime;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;

public class PagoFacilService {

    private static final ConcurrentHashMap<String, EstadoPago> TRANSACCIONES = new ConcurrentHashMap<>();

    public static class PagoData {
        private final String idTransaccion;
        private final String qrBase64;
        private final String estado;

        public PagoData(String idTransaccion, String qrBase64, String estado) {
            this.idTransaccion = idTransaccion;
            this.qrBase64 = qrBase64;
            this.estado = estado;
        }

        public String getIdTransaccion() {
            return idTransaccion;
        }

        public String getQrBase64() {
            return qrBase64;
        }

        public String getEstado() {
            return estado;
        }
    }

    public PagoData generarQr(Double monto, String concepto) {
        String idTransaccion = UUID.randomUUID().toString().replace("-", "").substring(0, 16).toUpperCase();
        String qr = generarQrBase64Simulado(idTransaccion, monto, concepto);
        TRANSACCIONES.put(idTransaccion, new EstadoPago("PENDIENTE", monto));
        return new PagoData(idTransaccion, qr, "PENDIENTE");
    }

    public String consultarEstadoPago(String idTransaccion) {
        EstadoPago estado = TRANSACCIONES.get(idTransaccion);
        return estado == null ? "NO_ENCONTRADO" : estado.getEstado();
    }

    private static String generarQrBase64Simulado(String idTransaccion, Double monto, String concepto) {
        String qrPayload = "PAGOFACIL|" + idTransaccion + "|" + String.format("%.2f", monto) + "|" + concepto;
        return java.util.Base64.getEncoder().encodeToString(qrPayload.getBytes(java.nio.charset.StandardCharsets.UTF_8));
    }

    private static class EstadoPago {
        private final String estado;
        private final Double monto;

        EstadoPago(String estado, Double monto) {
            this.estado = estado;
            this.monto = monto;
        }

        String getEstado() {
            return estado;
        }

        @SuppressWarnings("unused")
        Double getMonto() {
            return monto;
        }
    }
}
