package com.tecnoweb.correo.shared.infra.email;

import com.tecnoweb.correo.modules.ventas.PagoFacilService;
import com.tecnoweb.correo.shared.core.dto.ResponseDTO;
import com.tecnoweb.correo.shared.infra.logging.AppLogger;

public class EmailTestService {

    private final MailCredentials credentials;
    private final PagoFacilService pagoFacilService;

    public EmailTestService() {
        this.credentials = new MailCredentials();
        this.pagoFacilService = new PagoFacilService();
    }

    public void enviarPrueba(String destinatario) {
        if (destinatario == null || destinatario.isBlank()) {
            AppLogger.error("EMAIL_TEST", "Destinatario no valido");
            return;
        }

        AppLogger.info("EMAIL_TEST", "Generando QR de prueba con PagoFacil...");
        PagoFacilService.PagoData pagoData = pagoFacilService.generarQr(
                0.01,
                "Producto de prueba",
                "Juan Perez",
                "123456789",
                "+591 70123456",
                destinatario,
                "CLI-001",
                "TX-TEST-001");

        SMTPService smtpService = new SMTPService(credentials);

        boolean tieneQr = pagoData.getQrBase64() != null && !pagoData.getQrBase64().isBlank();
        if (tieneQr) {
            String[][] data = new String[][]{
                    {"ID", "ESTADO", "PRODUCTO", "CANTIDAD", "TOTAL", "TIPO_PAGO", "TRANSACCION"},
                    {"TEST", pagoData.getEstado(), "Producto de prueba", "1", "0.01", "CONTADO", pagoData.getIdTransaccion()}
            };
            ResponseDTO response = new ResponseDTO("Pago con QR de prueba", data, null);
            response.setInlineImageBase64(pagoData.getQrBase64());
            response.setInlineImageContentId("qrPagoFacil");
            smtpService.mensaje(destinatario, response);
        } else {
            smtpService.mensajeErrorTexto(destinatario, "No se recibio QR en la respuesta de PagoFacil.");
        }

        AppLogger.success("EMAIL_TEST", "Correo de prueba con QR enviado a " + destinatario);
    }
}
