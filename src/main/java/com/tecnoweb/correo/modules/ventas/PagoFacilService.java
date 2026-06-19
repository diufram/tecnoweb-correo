package com.tecnoweb.correo.modules.ventas;

import com.tecnoweb.correo.shared.infra.logging.AppLogger;
import io.github.cdimascio.dotenv.Dotenv;
import java.io.IOException;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.UUID;
import okhttp3.MediaType;
import okhttp3.OkHttpClient;
import okhttp3.Request;
import okhttp3.RequestBody;
import okhttp3.Response;
import org.json.JSONArray;
import org.json.JSONObject;

public class PagoFacilService {

    private static final MediaType JSON = MediaType.get("application/json; charset=utf-8");
    private static final MediaType EMPTY_BODY = MediaType.get("text/plain; charset=utf-8");
    private static final OkHttpClient CLIENT = new OkHttpClient();

    private final String baseUrl;
    private final String tcTokenSecret;
    private final String tcTokenService;
    private final String callbackUrl;

    public PagoFacilService() {
        Dotenv dotenv = Dotenv.load();
        this.baseUrl = normalizeUrl(dotenv.get("URL_PAGO_FASIL"));
        this.callbackUrl = clean(dotenv.get("URL_CALLBACK"));
        this.tcTokenSecret = clean(dotenv.get("TC_TOKEN_SECRET"));
        this.tcTokenService = clean(dotenv.get("TC_TOKEN_SERVICE"));
    }

    public PagoData generarQr(Double monto, String concepto, String clientName, String documentId, String phoneNumber,
            String email, String clientCode, String paymentNumber) {
        String accessToken = login();
        if (accessToken == null) {
            AppLogger.error("PAGOFACIL", "No se pudo autenticar con PagoFacil");
            throw new IllegalStateException("No se pudo autenticar con PagoFacil");
        }

        String idTransaccion = paymentNumber != null && !paymentNumber.isBlank() ? paymentNumber
                : generarIdTransaccion();
        Double montoRedondeado = money(monto);

        try {
            JSONObject body = new JSONObject();
            body.put("paymentMethod", 34);
            body.put("clientName", clientName == null ? "" : clientName);
            body.put("documentType", 1);
            body.put("documentId", documentId == null ? "" : documentId);
            body.put("phoneNumber", phoneNumber == null ? "" : phoneNumber);
            body.put("email", email == null ? "" : email);
            body.put("paymentNumber", idTransaccion);
            body.put("amount", montoRedondeado);
            body.put("currency", 2);
            body.put("clientCode", clientCode == null ? "" : clientCode);
            body.put("callbackUrl", callbackUrl);

            JSONObject item = new JSONObject();
            item.put("serial", 1);
            item.put("product", concepto);
            item.put("quantity", 1);
            item.put("price", montoRedondeado);
            item.put("discount", 0);
            item.put("total", montoRedondeado);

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
                    throw new IllegalStateException("Respuesta no exitosa al generar QR: HTTP " + response.code());
                }

                JSONObject json = new JSONObject(responseBody);
                if (json.optInt("error", -1) != 0) {
                    throw new IllegalStateException("Error en respuesta de generar QR: " + json.optString("message"));
                }

                JSONObject values = json.optJSONObject("values");
                if (values == null) {
                    throw new IllegalStateException("La respuesta de generar QR no contiene 'values'");
                }

                String transactionId = values.optString("transactionId", idTransaccion);
                String qrBase64 = values.optString("qrBase64", "");
                String estado = values.optInt("status", 1) == 1 ? "PENDIENTE" : "ERROR";
                return new PagoData(transactionId, idTransaccion, qrBase64, estado);
            }
        } catch (IOException e) {
            throw new IllegalStateException("Error de red al generar QR: " + e.getMessage(), e);
        }
    }

    private String login() {
        if (tcTokenSecret == null || tcTokenSecret.isBlank() || tcTokenService == null || tcTokenService.isBlank()
                || baseUrl == null || baseUrl.isBlank()) {
            AppLogger.error("PAGOFACIL", "Faltan variables de entorno para PagoFacil");
            return null;
        }

        Request request = new Request.Builder()
                .url(baseUrl + "login")
                .post(RequestBody.create("", EMPTY_BODY))
                .addHeader("tcTokenSecret", tcTokenSecret)
                .addHeader("tcTokenService", tcTokenService)
                .addHeader("Accept", "*/*")
                .build();

        try (Response response = CLIENT.newCall(request).execute()) {
            String responseBody = response.body() != null ? response.body().string() : "";
            AppLogger.info("PAGOFACIL", "Login URL: " + baseUrl + "login");
            AppLogger.info("PAGOFACIL", "Login tcTokenSecret: " + mask(tcTokenSecret));
            AppLogger.info("PAGOFACIL", "Login tcTokenService: " + mask(tcTokenService));
            AppLogger.info("PAGOFACIL", "Login response HTTP: " + response.code());
            AppLogger.info("PAGOFACIL", "Login response body: " + responseBody);
            if (!response.isSuccessful() || responseBody.isBlank()) {
                AppLogger.error("PAGOFACIL", "Login fallido HTTP " + response.code());
                return null;
            }

            JSONObject json = new JSONObject(responseBody);
            if (json.optInt("status", 0) != 1) {
                AppLogger.error("PAGOFACIL", "Login fallido: " + json.optString("message"));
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

    public static String generarPaymentNumber() {
        return UUID.randomUUID().toString().replace("-", "").substring(0, 16).toUpperCase();
    }

    private static String generarIdTransaccion() {
        return generarPaymentNumber();
    }

    private static double money(double value) {
        return BigDecimal.valueOf(value).setScale(2, RoundingMode.HALF_UP).doubleValue();
    }

    private static String normalizeUrl(String url) {
        url = clean(url);
        if (url == null || url.isBlank()) {
            return "";
        }
        return url.endsWith("/") ? url : url + "/";
    }

    private static String clean(String value) {
        return value == null ? null : value.trim();
    }

    private static String mask(String value) {
        if (value == null) {
            return "NULL";
        }
        if (value.isBlank()) {
            return "VACIO";
        }
        if (value.length() <= 8) {
            return "len=" + value.length() + ", value=***";
        }
        return "len=" + value.length()
                + ", start=" + value.substring(0, 4)
                + ", end=" + value.substring(value.length() - 4);
    }

    public static class PagoData {
        private final String idTransaccion;
        private final String paymentNumber;
        private final String qrBase64;
        private final String estado;

        public PagoData(String idTransaccion, String paymentNumber, String qrBase64, String estado) {
            this.idTransaccion = idTransaccion;
            this.paymentNumber = paymentNumber;
            this.qrBase64 = qrBase64;
            this.estado = estado;
        }

        public String getIdTransaccion() {
            return idTransaccion;
        }

        public String getPaymentNumber() {
            return paymentNumber;
        }

        public String getQrBase64() {
            return qrBase64;
        }

        public String getEstado() {
            return estado;
        }
    }
}
