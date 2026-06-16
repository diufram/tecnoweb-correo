package com.tecnoweb.correo.shared.infra.email;

public class SMTPService {

    private final SmtpSocketClient smtpSocketClient;

    public SMTPService(MailCredentials credentials) {
        this.smtpSocketClient = new SmtpSocketClient(credentials);
    }

    public void mensaje(String email, String content) {
        smtpSocketClient.sendEmail(email, "Respuesta del sistema", content);
    }

    public void mensajeError(String email, String texto) {
        smtpSocketClient.sendEmail(email, "Error", texto);
    }
}
