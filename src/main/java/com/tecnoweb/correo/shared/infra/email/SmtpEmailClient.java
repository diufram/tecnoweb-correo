package com.tecnoweb.correo.shared.infra.email;

import java.util.Properties;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.mail.Authenticator;
import javax.mail.Message;
import javax.mail.MessagingException;
import javax.mail.PasswordAuthentication;
import javax.mail.Session;
import javax.mail.Transport;
import javax.mail.internet.InternetAddress;
import javax.mail.internet.MimeMessage;

public class SmtpEmailClient {

    private static final Logger LOGGER = Logger.getLogger(SmtpEmailClient.class.getName());

    private final MailCredentials credentials;

    public SmtpEmailClient(MailCredentials credentials) {
        this.credentials = credentials;
    }

    public void sendEmail(String destinatario, String asunto, String cuerpo) {
        Properties props = new Properties();
        props.put("mail.smtp.host", credentials.getMailHost());
        props.put("mail.smtp.port", String.valueOf(credentials.getPortSmtp()));
        props.put("mail.smtp.auth", String.valueOf(credentials.isSmtpAuth()));
        props.put("mail.smtp.ssl.trust", credentials.getMailHost());
        props.put("mail.smtp.connectiontimeout", "30000");
        props.put("mail.smtp.timeout", "60000");
        props.put("mail.smtp.writetimeout", "30000");
        props.put("mail.smtp.localhost", "mail.tecnoweb.org.bo");
        props.put("mail.debug", "true");

        if (credentials.getPortSmtp() == 587) {
            props.put("mail.smtp.starttls.enable", "true");
        } else if (credentials.getPortSmtp() == 465) {
            props.put("mail.smtp.ssl.enable", "true");
        }

        Session session;
        if (credentials.isSmtpAuth()) {
            session = Session.getInstance(props, new Authenticator() {
                @Override
                protected PasswordAuthentication getPasswordAuthentication() {
                    return new PasswordAuthentication(credentials.getMailUser(), credentials.getMailPass());
                }
            });
        } else {
            session = Session.getInstance(props);
        }

        try {
            LOGGER.info("Preparando envio a: " + destinatario + " usando host=" + credentials.getMailHost()
                    + " puerto=" + credentials.getPortSmtp() + " auth=" + credentials.isSmtpAuth());
            Message message = new MimeMessage(session);
            message.setFrom(new InternetAddress(credentials.getMailEmail()));
            message.setRecipients(Message.RecipientType.TO, InternetAddress.parse(destinatario));
            message.setSubject(asunto);
            message.setContent(cuerpo, "text/html; charset=utf-8");

            Transport.send(message);
            LOGGER.info("Correo enviado con exito a: " + destinatario + " | asunto: " + asunto);
        } catch (MessagingException e) {
            LOGGER.log(Level.WARNING, "Error enviando correo a " + destinatario, e);
        }
    }
}
