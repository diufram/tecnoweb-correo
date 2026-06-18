package com.tecnoweb.correo.shared.infra.email;

import com.tecnoweb.correo.modules.ventas.PagoFacilService;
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

        String content = renderQrEmail(pagoData);

        SMTPService smtpService = new SMTPService(credentials);
        if (pagoData.getQrBase64() != null && !pagoData.getQrBase64().isBlank()) {
            smtpService.mensajeConImagen(destinatario, content, pagoData.getQrBase64(), "qrPagoFacil");
        } else {
            smtpService.mensaje(destinatario, content);
        }
        AppLogger.success("EMAIL_TEST", "Correo de prueba con QR enviado a " + destinatario);
    }

    private String renderQrEmail(PagoFacilService.PagoData pagoData) {
        boolean tieneQr = pagoData.getQrBase64() != null && !pagoData.getQrBase64().isBlank();
        String qrBlock = tieneQr
                ? "<div style='background:#ffffff;border:1px solid #e5e7eb;border-radius:18px;padding:18px;display:inline-block;box-shadow:0 10px 28px rgba(15,23,42,0.10);'>"
                        + "<img src='cid:qrPagoFacil' alt='QR PagoFacil' style='display:block;width:290px;max-width:100%;height:auto;border-radius:10px;'/>"
                        + "</div>"
                : "<div style='background:#fff1f2;border:1px solid #fecdd3;border-radius:14px;padding:18px;color:#be123c;'>No se recibio QR en la respuesta de PagoFacil.</div>";

        return "<div style='margin:0;padding:0;background:#f4f7fb;font-family:Arial,Helvetica,sans-serif;color:#1f2937;'>"
                + "<div style='max-width:620px;margin:0 auto;padding:32px 16px;'>"
                + "<div style='background:#0f766e;border-radius:24px 24px 0 0;padding:26px 30px;color:#ffffff;'>"
                + "<div style='font-size:13px;letter-spacing:0.12em;text-transform:uppercase;opacity:0.86;'>SanaMed</div>"
                + "<h1 style='margin:8px 0 0;font-size:28px;line-height:1.2;font-weight:700;'>Pago con QR</h1>"
                + "<p style='margin:8px 0 0;font-size:15px;line-height:1.5;opacity:0.92;'>Escanea el codigo desde tu app bancaria para completar la prueba de pago.</p>"
                + "</div>"
                + "<div style='background:#ffffff;border-radius:0 0 24px 24px;padding:30px;box-shadow:0 18px 45px rgba(15,23,42,0.10);'>"
                + "<div style='text-align:center;margin-bottom:26px;'>"
                + qrBlock
                + "</div>"
                + "<div style='background:#f8fafc;border:1px solid #e2e8f0;border-radius:18px;padding:18px 20px;margin-bottom:22px;'>"
                + "<div style='display:flex;justify-content:space-between;gap:14px;border-bottom:1px solid #e5e7eb;padding-bottom:12px;margin-bottom:12px;'>"
                + "<span style='font-size:13px;color:#64748b;text-transform:uppercase;letter-spacing:0.08em;'>Transaccion</span>"
                + "<strong style='font-size:16px;color:#0f172a;'>" + escape(pagoData.getIdTransaccion()) + "</strong>"
                + "</div>"
                + "<div style='display:flex;justify-content:space-between;gap:14px;border-bottom:1px solid #e5e7eb;padding-bottom:12px;margin-bottom:12px;'>"
                + "<span style='font-size:13px;color:#64748b;text-transform:uppercase;letter-spacing:0.08em;'>Estado</span>"
                + "<strong style='font-size:14px;color:#92400e;background:#fef3c7;border-radius:999px;padding:5px 12px;'>" + escape(pagoData.getEstado()) + "</strong>"
                + "</div>"
                + "<div style='display:flex;justify-content:space-between;gap:14px;'>"
                + "<span style='font-size:13px;color:#64748b;text-transform:uppercase;letter-spacing:0.08em;'>Monto</span>"
                + "<strong style='font-size:16px;color:#0f172a;'>0.01 BOB</strong>"
                + "</div>"
                + "</div>"
                + "<p style='margin:0;font-size:13px;line-height:1.6;color:#64748b;text-align:center;'>Este correo fue generado para probar la integracion con PagoFacil QR Master.</p>"
                + "</div>"
                + "</div>"
                + "</div>";
    }

    private static String escape(String text) {
        if (text == null) {
            return "";
        }
        return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
}
