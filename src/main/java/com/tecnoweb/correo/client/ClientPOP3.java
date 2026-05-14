/*
 * Click nbfs://nbhost/SystemFileSystem/Templates/Licenses/license-default.txt to change this license
 * Click nbfs://nbhost/SystemFileSystem/Templates/Classes/Class.java to edit this template
 */
package com.tecnoweb.correo.client;

import com.tecnoweb.correo.dato.CredentialDTO;
import com.tecnoweb.correo.shared.core.application.EmailCommandApplicationService;
import com.tecnoweb.correo.shared.core.email.EmailMessage;

import java.io.IOException;
import java.util.Properties;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.mail.*;
import javax.mail.internet.InternetAddress;

/**
 *
 * @author USER
 */
public class ClientPOP3 {
    private static final Logger LOGGER = Logger.getLogger(ClientPOP3.class.getName());
    private CredentialDTO credencial;
    private final EmailCommandApplicationService applicationService;

    public ClientPOP3(CredentialDTO credentialDTO) {
        this.credencial = credentialDTO;// El puerto predeterminado para POP3 es 110
        this.applicationService = new EmailCommandApplicationService();
    }

    public void iniciar() {
        while (true) {
            try {
                procesarMensaje();
            } catch (Exception e) {
                LOGGER.log(Level.WARNING, "POP3 error", e);
            }

            try {
                Thread.sleep(5000);
            } catch (InterruptedException ignored) {}
        }
    }

    public void procesarMensaje() throws Exception {
        Store store = null;
        Folder folder = null;
        try {
            LOGGER.info("Intentando conectar al servidor POP3...");

            Properties properties = new Properties();
            properties.put("mail.pop3.host", credencial.getMail_host());
            properties.put("mail.pop3.port", credencial.getPort_pop3());
            properties.put("mail.pop3.auth", "true");

            Session session = Session.getDefaultInstance(properties);
            store = session.getStore("pop3");
            store.connect(credencial.getMail_host(), credencial.getPort_pop3(), credencial.getMail_user(), credencial.getMail_pass());
            folder = store.getFolder("INBOX");
            folder.open(Folder.READ_WRITE);

            Message[] messages = folder.getMessages();
            LOGGER.info("Cantidad de mensajes: " + messages.length);

            if (messages.length == 0) return;

            for (int i = 0; i < messages.length; i++) {
                Message message = messages[i];
                try {
                    String from = ((InternetAddress) message.getFrom()[0]).getAddress();
                    String subject = message.getSubject();
                    String body = getTextFromMessage(message);

                    LOGGER.info("Procesando mensaje " + (i + 1) + " de " + messages.length + " de: " + from);

                    String receptor = from;
                    String asunto = subject;
                    String cuerpo = body;
                    LOGGER.fine("Asunto: " + asunto);
                    LOGGER.fine("Cuerpo: " + cuerpo);

                    EmailMessage emailMessage = new EmailMessage(receptor, asunto, cuerpo);
                    applicationService.process(credencial, emailMessage);
                } catch (Exception e) {
                    LOGGER.log(Level.WARNING, "Error al procesar mensaje", e);
                } finally {
                    try {
                        message.setFlag(Flags.Flag.DELETED, true);
                    } catch (Exception e) {
                        LOGGER.log(Level.WARNING, "No se pudo marcar el mensaje como eliminado", e);
                    }
                }
            }

        } finally {
            if (folder != null && folder.isOpen()) folder.close(true);
            if (store != null && store.isConnected()) store.close();
        }
    }

    private static String getTextFromMessage(Message message) throws MessagingException, IOException {
        if (message.isMimeType("text/plain")) {
            return message.getContent().toString();
        } else if (message.isMimeType("multipart/*")) {
            Multipart multipart = (Multipart) message.getContent();
            StringBuilder result = new StringBuilder();
            for (int i = 0; i < multipart.getCount(); i++) {
                BodyPart bodyPart = multipart.getBodyPart(i);
                if (bodyPart.isMimeType("text/plain")) {
                    result.append(bodyPart.getContent().toString());
                }
            }
            return result.toString();
        }
        return "";
    }
}
