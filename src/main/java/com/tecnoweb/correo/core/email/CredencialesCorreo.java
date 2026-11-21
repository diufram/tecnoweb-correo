package com.tecnoweb.correo.core.email;

import io.github.cdimascio.dotenv.Dotenv;
import java.util.Locale;

public class CredencialesCorreo {

    private final String mailHost;
    private final String mailEmail;
    private final String mailUser;
    private final String mailPass;
    private final int portPop3;
    private final int portSmtp;
    private final boolean smtpAuth;

    public CredencialesCorreo() {
        Dotenv dotenv = Dotenv.load();
        
        this.mailHost = dotenv.get("MAIL_HOST");
        this.mailEmail = dotenv.get("MAIL_EMAIL");
        this.mailUser = dotenv.get("MAIL_USER");
        this.mailPass = dotenv.get("MAIL_PASS");
        this.portPop3 = Integer.parseInt(dotenv.get("MAIL_PORT_POP3"));
        this.portSmtp = Integer.parseInt(dotenv.get("MAIL_PORT_SMTP"));

        String smtpAuthValue = dotenv.get("MAIL_SMTP_AUTH");
        if (smtpAuthValue == null || smtpAuthValue.trim().isEmpty()) {
            this.smtpAuth = this.portSmtp != 25;
        } else {
            this.smtpAuth = "true".equalsIgnoreCase(smtpAuthValue.trim().toLowerCase(Locale.ROOT));
        }
    }

    public String getServidor() {
        return mailHost;
    }

    public String getCorreo() {
        return mailEmail;
    }

    public String getUsuario() {
        return mailUser;
    }

    public String getContrasenia() {
        return mailPass;
    }

    public int getPuertoPop3() {
        return portPop3;
    }

    public int getPuertoSmtp() {
        return portSmtp;
    }

    public boolean usaAutenticacionSmtp() {
        return smtpAuth;
    }
}
