package com.tecnoweb.correo.modules.ventas;

import com.tecnoweb.correo.modules.pago.PagoService;
import com.tecnoweb.correo.modules.pago.PagoService.CallbackResultado;
import com.tecnoweb.correo.shared.infra.logging.AppLogger;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.HashMap;
import java.util.Map;

@RestController("/callback")
@CrossOrigin(origins = "*")
public class CallbackController {

    private final PagoService pagoService = new PagoService();

    @PostMapping("/callback")
    public ResponseEntity<Map<String, Object>> handleCallback(@RequestBody Map<String, Object> payload) {
        AppLogger.info("CALLBACK", "Recibido callback de PagoFácil: " + payload);

        CallbackResultado resultado = pagoService.procesarCallback(payload);

        Map<String, Object> response = new HashMap<>();
        response.put("message", resultado.getMensaje());

        switch (resultado.getTipo()) {
            case EXITO:
                response.put("status", "success");
                response.put("cuotaId", resultado.getCuotaId());
                response.put("planPagoId", resultado.getPlanPagoId());
                response.put("tipoPlan", resultado.getTipoPlan());
                response.put("planEstado", resultado.isPlanCompletado() ? "COMPLETADO" : "PENDIENTE");
                response.put("transactionId", resultado.getTransactionId());
                break;

            case YA_PROCESADO:
                response.put("status", "already_processed");
                response.put("cuotaId", resultado.getCuotaId());
                break;

            case IGNORADO:
                response.put("status", "ignored");
                break;

            case ERROR:
            default:
                response.put("status", "error");
                break;
        }

        return ResponseEntity.ok(response);
    }
}
