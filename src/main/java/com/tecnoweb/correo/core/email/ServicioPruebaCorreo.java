package com.tecnoweb.correo.core.email;

import com.tecnoweb.correo.core.logging.Bitacora;

/**
 * Sends a basic connectivity test email via SMTP using the Mesa de ayuda template.
 */
public class ServicioPruebaCorreo {

    private static final String LOG_SOURCE = "EMAIL_TEST";

    private final ServicioSmtp smtpService;

    public ServicioPruebaCorreo() {
        this(new CredencialesCorreo());
    }

    public ServicioPruebaCorreo(CredencialesCorreo credentials) {
        this.smtpService = new ServicioSmtp(credentials);
    }

    public void enviarCorreoPrueba(String recipient) {
        Bitacora.informar(LOG_SOURCE, "Sending basic test email to " + recipient);
        smtpService.enviarMensajePrueba(recipient);
        Bitacora.exito(LOG_SOURCE, "Test email dispatched to " + recipient);
    }
}
