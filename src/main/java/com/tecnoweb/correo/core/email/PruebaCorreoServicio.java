package com.tecnoweb.correo.core.email;

import com.tecnoweb.correo.core.logging.Bitacora;

/**
 * Sends a basic connectivity test email via SMTP using the Mesa de ayuda template.
 */
public class PruebaCorreoServicio {

    private static final String LOG_SOURCE = "EMAIL_TEST";

    private final SmtpServicio smtpServicio;

    public PruebaCorreoServicio() {
        this(new CredencialesCorreo());
    }

    public PruebaCorreoServicio(CredencialesCorreo credentials) {
        this.smtpServicio = new SmtpServicio(credentials);
    }

    public void enviarCorreoPrueba(String recipient) {
        Bitacora.informar(LOG_SOURCE, "Sending basic test email to " + recipient);
        smtpServicio.enviarMensajePrueba(recipient);
        Bitacora.exito(LOG_SOURCE, "Test email dispatched to " + recipient);
    }
}
