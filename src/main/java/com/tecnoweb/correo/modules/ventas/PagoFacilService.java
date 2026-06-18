package com.tecnoweb.correo.modules.ventas;

import com.tecnoweb.correo.shared.infra.logging.AppLogger;
import io.github.cdimascio.dotenv.Dotenv;
import java.io.IOException;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;
import org.json.JSONArray;
import org.json.JSONObject;

public class PagoFacilService {

    private static final MediaType JSON = MediaType.get("application/json; charset=utf-8");
    private static final ConcurrentHashMap<String, EstadoPago> TRANSACCIONES = new ConcurrentHashMap<>();
    private static final OkHttpClient CLIENT = new OkHttpClient();

    private final String baseUrl;
    private final String tcTokenSecret;
    private final String tcTokenService;
    private final String callbackUrl;

    public PagoFacilService() {
        Dotenv dotenv = Dotenv.load();
        this.baseUrl = normalizeUrl(dotenv.get("URL_PAGO_FASIL"));
        this.callbackUrl = dotenv.get("URL_CALLBACK");
        this.tcTokenSecret = dotenv.get("TC_TOKEN_SECRET");
        this.tcTokenService = dotenv.get("TC_TOKEN_SERVICE");
    }

    public PagoData generarQr(Double monto, String concepto, String clientName, String documentId, String phoneNumber, String email, String clientCode, String paymentNumber) {
        String accessToken = login();
        if (accessToken == null) {
            AppLogger.error("PAGOFACIL", "No se pudo autenticar con PagoFacil");
            return generarQrSimulado(monto, concepto);
        }

        String idTransaccion = paymentNumber != null && !paymentNumber.isBlank() ? paymentNumber : generarIdTransaccion();
        TRANSACCIONES.put(idTransaccion, new EstadoPago("PENDIENTE", monto));

        try {
            JSONObject body = new JSONObject();
            body.put("paymentMethod", 34);
            body.put("clientName", clientName == null ? "" : clientName);
            body.put("documentType", 1);
            body.put("documentId", documentId == null ? "" : documentId);
            body.put("phoneNumber", phoneNumber == null ? "" : phoneNumber);
            body.put("email", email == null ? "" : email);
            body.put("paymentNumber", idTransaccion);
            body.put("amount", monto);
            body.put("currency", 2);
            body.put("clientCode", clientCode == null ? "" : clientCode);
            body.put("callbackUrl", callbackUrl);

            JSONObject item = new JSONObject();
            item.put("serial", 1);
            item.put("product", concepto);
            item.put("quantity", 1);
            item.put("price", monto);
            item.put("discount", 0);
            item.put("total", monto);

            JSONArray orderDetail = new JSONArray();
            orderDetail.put(item);
            body.put("orderDetail", orderDetail);

            Request request = new Request.Builder()
                    .url(baseUrl + "generate-qr")
                    .post(RequestBody.create(body.toString(), JSON))
                    .addHeader("Authorization", "Bearer " + accessToken)
                    .addHeader("Content-Type", "application/json")
                    .addHeader("Response-Language", "es")
                    .build();

            try (Response response = CLIENT.newCall(request).execute()) {
                String responseBody = response.body() != null ? response.body().string() : "";
                if (!response.isSuccessful() || responseBody.isBlank()) {
                    AppLogger.warning("PAGOFACIL", "Respuesta no exitosa al generar QR: " + response.code());
                    return generarQrSimulado(monto, concepto);
                }

                JSONObject json = new JSONObject(responseBody);
                if (json.optInt("error", -1) != 0) {
                    AppLogger.warning("PAGOFACIL", "Error en respuesta de generar QR: " + json.optString("message"));
                    return generarQrSimulado(monto, concepto);
                }

                JSONObject values = json.optJSONObject("values");
                if (values == null) {
                    return generarQrSimulado(monto, concepto);
                }

                String transactionId = values.optString("transactionId", idTransaccion);
                String qrBase64 = values.optString("qrBase64", "");
                String estado = values.optInt("status", 1) == 1 ? "PENDIENTE" : "ERROR";
                TRANSACCIONES.put(transactionId, new EstadoPago(estado, monto));
                return new PagoData(transactionId, qrBase64, estado);
            }
        } catch (IOException e) {
            AppLogger.error("PAGOFACIL", "Error de red al generar QR: " + e.getMessage());
            return generarQrSimulado(monto, concepto);
        }
    }

    public String consultarEstadoPago(String idTransaccion) {
        EstadoPago estado = TRANSACCIONES.get(idTransaccion);
        return estado == null ? "NO_ENCONTRADO" : estado.getEstado();
    }

    public void actualizarEstadoPago(String idTransaccion, String estado) {
        if (idTransaccion == null || estado == null) {
            return;
        }
        EstadoPago actual = TRANSACCIONES.get(idTransaccion);
        TRANSACCIONES.put(idTransaccion, new EstadoPago(estado, actual == null ? null : actual.getMonto()));
    }

    private String login() {
        if (tcTokenSecret == null || tcTokenService == null || baseUrl == null) {
            AppLogger.error("PAGOFACIL", "Faltan variables de entorno para PagoFacil");
            return null;
        }

        Request request = new Request.Builder()
                .url(baseUrl + "login")
                .post(RequestBody.create("", JSON))
                .addHeader("tcTokenSecret", tcTokenSecret)
                .addHeader("tcTokenService", tcTokenService)
                .addHeader("Content-Type", "application/json")
                .addHeader("Response-Language", "es")
                .build();

        try (Response response = CLIENT.newCall(request).execute()) {
            String responseBody = response.body() != null ? response.body().string() : "";
            if (!response.isSuccessful() || responseBody.isBlank()) {
                AppLogger.warning("PAGOFACIL", "Login fallido HTTP " + response.code());
                return null;
            }

            JSONObject json = new JSONObject(responseBody);
            if (json.optInt("status", 0) != 1) {
                AppLogger.warning("PAGOFACIL", "Login fallido: " + json.optString("message"));
                return null;
            }

            JSONObject values = json.optJSONObject("values");
            if (values == null) {
                return null;
            }

            String token = values.optString("accessToken", "");
            return token.isBlank() ? null : token;
        } catch (IOException e) {
            AppLogger.error("PAGOFACIL", "Error de red en login: " + e.getMessage());
            return null;
        }
    }

    private PagoData generarQrSimulado(Double monto, String concepto) {
        String idTransaccion = generarIdTransaccion();
        String qrPayload = "PAGOFACIL|" + idTransaccion + "|" + String.format("%.2f", monto) + "|" + concepto;
        String qrBase64 = java.util.Base64.getEncoder().encodeToString(qrPayload.getBytes(java.nio.charset.StandardCharsets.UTF_8));
        TRANSACCIONES.put(idTransaccion, new EstadoPago("PENDIENTE", monto));
        return new PagoData(idTransaccion, qrBase64, "PENDIENTE");
    }

    private static String generarIdTransaccion() {
        return UUID.randomUUID().toString().replace("-", "").substring(0, 16).toUpperCase();
    }

    private static String normalizeUrl(String url) {
        if (url == null || url.isBlank()) {
            return "";
        }
        return url.endsWith("/") ? url : url + "/";
    }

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

        Double getMonto() {
            return monto;
        }
    }
}
