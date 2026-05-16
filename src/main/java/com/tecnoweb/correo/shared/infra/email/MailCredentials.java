package com.tecnoweb.correo.shared.infra.email;

import io.github.cdimascio.dotenv.Dotenv;
import java.util.Locale;

public class MailCredentials {

    private final String mailHost;
    private final String mailEmail;
    private final String mailUser;
    private final String mailPass;
    private final int portPop3;
    private final int portSmtp;
    private final boolean smtpAuth;

    public MailCredentials() {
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

    public String getMailHost() {
        return mailHost;
    }

    public String getMailEmail() {
        return mailEmail;
    }

    public String getMailUser() {
        return mailUser;
    }

    public String getMailPass() {
        return mailPass;
    }

    public int getPortPop3() {
        return portPop3;
    }

    public int getPortSmtp() {
        return portSmtp;
    }

    public boolean isSmtpAuth() {
        return smtpAuth;
    }
}
