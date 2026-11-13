package com.tecnoweb.correo.shared.infra.email;

import com.tecnoweb.correo.shared.infra.logging.AppLogger;

/**
 * Sends a basic connectivity test email via SMTP using the Mesa de ayuda template.
 */
public class EmailTestService {

    private static final String LOG_SOURCE = "EMAIL_TEST";

    private final SMTPService smtpService;

    public EmailTestService() {
        this(new MailCredentials());
    }

    public EmailTestService(MailCredentials credentials) {
        this.smtpService = new SMTPService(credentials);
    }

    public void sendTestEmail(String recipient) {
        AppLogger.info(LOG_SOURCE, "Sending basic test email to " + recipient);
        smtpService.sendTestMessage(recipient);
        AppLogger.success(LOG_SOURCE, "Test email dispatched to " + recipient);
    }
}
