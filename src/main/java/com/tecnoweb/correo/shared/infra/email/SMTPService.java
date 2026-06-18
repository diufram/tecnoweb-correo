package com.tecnoweb.correo.shared.infra.email;

public class SMTPService {

    private final SmtpSocketClient smtpSocketClient;

    public SMTPService(MailCredentials credentials) {
        this.smtpSocketClient = new SmtpSocketClient(credentials);
    }

    public void mensaje(String email, String content) {
        smtpSocketClient.sendEmail(email, "Respuesta del sistema", content);
    }

    public void mensajeConImagen(String email, String content, String imageBase64, String contentId) {
        smtpSocketClient.sendEmailWithInlineImage(email, "Respuesta del sistema", content, imageBase64, contentId);
    }

    public void mensajeError(String email, String texto) {
        smtpSocketClient.sendEmail(email, "Error", texto);
    }
}
