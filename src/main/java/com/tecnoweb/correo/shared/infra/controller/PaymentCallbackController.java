package com.tecnoweb.correo.shared.infra.controller;

import com.tecnoweb.correo.shared.infra.logging.AppLogger;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@CrossOrigin(origins = "*") // Permitir solicitudes desde cualquier origen (ajustar según necesidades)
public class PaymentCallbackController {

    @PostMapping("/callback-payment")
    public ResponseEntity<Map<String, Object>> handlePaymentCallback(@RequestBody Map<String, Object> payload) {
        AppLogger.info("PAYMENT", "Callback de pago recibido: " + payload);
        
        // Retornamos un json de respuesta con status de éxito y los datos recibidos para verificación
        return ResponseEntity.ok(Map.of(
            "status", "success",
            "message", "Callback recibido correctamente",
            "receivedData", payload
        ));
    }

    @GetMapping("/callback-payment")
    public ResponseEntity<String> handlePaymentCallbackGet() {
        AppLogger.info("PAYMENT", "Callback de pago recibido (GET): " );
        return ResponseEntity.ok("Hola");
    }

}
