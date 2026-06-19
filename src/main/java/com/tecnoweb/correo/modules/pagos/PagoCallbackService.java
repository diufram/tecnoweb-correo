package com.tecnoweb.correo.modules.pagos;

import org.json.JSONObject;
import org.json.JSONException;

public class PagoCallbackService {

    private final PagoCallbackRepository pagoCallbackRepository;

    public PagoCallbackService() {
        this.pagoCallbackRepository = new PagoCallbackRepository();
    }

    public CallbackResult procesar(String body) {
        if (body == null || body.isBlank()) {
            return CallbackResult.badRequest("Body vacio");
        }

        JSONObject json;
        try {
            json = new JSONObject(body);
        } catch (JSONException e) {
            return CallbackResult.badRequest("JSON invalido");
        }
        String pedidoId = json.optString("PedidoID", "").trim();
        int estado = json.optInt("Estado", -1);

        if (pedidoId.isBlank()) {
            return CallbackResult.badRequest("PedidoID es obligatorio");
        }

        boolean pagado = estado == 2;
        boolean encontrado = pagoCallbackRepository.marcarPago(pedidoId, pagado);
        if (!encontrado) {
            return CallbackResult.notFound("PedidoID no encontrado");
        }

        if (pagado) {
            return CallbackResult.ok("Pago procesado");
        }
        return CallbackResult.ok("Callback recibido sin marcar pago");
    }

    public record CallbackResult(int statusCode, String message) {
        public static CallbackResult ok(String message) {
            return new CallbackResult(200, message);
        }

        public static CallbackResult badRequest(String message) {
            return new CallbackResult(400, message);
        }

        public static CallbackResult notFound(String message) {
            return new CallbackResult(404, message);
        }
    }
}
