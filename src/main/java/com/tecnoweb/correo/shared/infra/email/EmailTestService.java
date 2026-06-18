package com.tecnoweb.correo.shared.infra.email;

import com.tecnoweb.correo.shared.core.response.HtmlResponseRenderer;
import com.tecnoweb.correo.shared.infra.logging.AppLogger;

public class EmailTestService {

    private final MailCredentials credentials;
    private final HtmlResponseRenderer renderer;

    public EmailTestService() {
        this.credentials = new MailCredentials();
        this.renderer = new HtmlResponseRenderer();
    }

    public void enviarPrueba(String destinatario) {
        if (destinatario == null || destinatario.isBlank()) {
            AppLogger.error("EMAIL_TEST", "Destinatario no valido");
            return;
        }

        String content = renderer.renderResponse(
                new com.tecnoweb.correo.shared.core.dto.ResponseDTO(
                        "Prueba de correo",
                        new String[][]{
                            {"MENSAJE"},
                            {"Este es un correo de prueba enviado desde TecnoWeb Correo."},
                            {"Si recibiste este mensaje, la configuracion SMTP funciona correctamente."}
                        },
                        null
                )
        );

        SMTPService smtpService = new SMTPService(credentials);
        smtpService.mensaje(destinatario, content);
        AppLogger.success("EMAIL_TEST", "Correo de prueba enviado a " + destinatario);
    }
}
