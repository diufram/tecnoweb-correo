/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.tecnoweb.correo.client;

import com.tecnoweb.correo.dato.CredentialDTO;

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

/**
 *
 * @author USER
 */
public class ClientSMTP {

    private static final Logger LOGGER = Logger.getLogger(ClientSMTP.class.getName());

    private CredentialDTO credencial;

    public ClientSMTP(CredentialDTO credencial) {
        this.credencial = credencial;
    }
    public void enviarCorreo(String destinatario, String asunto, String cuerpo) {
        Properties props = new Properties();
        props.put("mail.smtp.host", credencial.getMail_host());
        props.put("mail.smtp.port", String.valueOf(credencial.getPort_smtp()));
        props.put("mail.smtp.auth", String.valueOf(credencial.isSmtp_auth()));
        props.put("mail.smtp.ssl.trust", credencial.getMail_host());
        props.put("mail.smtp.connectiontimeout", "30000");
        props.put("mail.smtp.timeout", "60000");
        props.put("mail.smtp.writetimeout", "30000");
        props.put("mail.smtp.localhost", "mail.tecnoweb.org.bo");
        props.put("mail.debug", "true");

        if (credencial.getPort_smtp() == 587) {
            props.put("mail.smtp.starttls.enable", "true");
        } else if (credencial.getPort_smtp() == 465) {
            props.put("mail.smtp.ssl.enable", "true");
        }

        Session session;
        if (credencial.isSmtp_auth()) {
            session = Session.getInstance(props, new Authenticator() {
                @Override
                protected PasswordAuthentication getPasswordAuthentication() {
                    return new PasswordAuthentication(credencial.getMail_user(), credencial.getMail_pass());
                }
            });
        } else {
            session = Session.getInstance(props);
        }

        try {
            LOGGER.info("Preparando envio a: " + destinatario + " usando host=" + credencial.getMail_host() + " puerto=" + credencial.getPort_smtp() + " auth=" + credencial.isSmtp_auth());
            Message message = new MimeMessage(session);
            message.setFrom(new InternetAddress(credencial.getMail_email()));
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
