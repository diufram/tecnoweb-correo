package com.tecnoweb.correo.shared.infra.email;

import com.tecnoweb.correo.shared.core.application.EmailCommandApplicationService;
import com.tecnoweb.correo.shared.core.email.EmailMessage;
import java.io.IOException;
import java.util.Properties;
import java.util.logging.Level;
import java.util.logging.Logger;
import javax.mail.BodyPart;
import javax.mail.Flags;
import javax.mail.Folder;
import javax.mail.Message;
import javax.mail.MessagingException;
import javax.mail.Multipart;
import javax.mail.Session;
import javax.mail.Store;
import javax.mail.internet.InternetAddress;

public class Pop3EmailClient {

    private static final Logger LOGGER = Logger.getLogger(Pop3EmailClient.class.getName());

    private final MailCredentials credentials;
    private final EmailCommandApplicationService applicationService;

    public Pop3EmailClient(MailCredentials credentials) {
        this.credentials = credentials;
        this.applicationService = new EmailCommandApplicationService();
    }

    public void start() {
        while (true) {
            try {
                processInbox();
            } catch (Exception e) {
                LOGGER.log(Level.WARNING, "POP3 error", e);
            }

            try {
                Thread.sleep(1000);
            } catch (InterruptedException ignored) {
            }
        }
    }

    public void processInbox() throws Exception {
        Store store = null;
        Folder folder = null;
        try {
            LOGGER.info("Intentando conectar al servidor POP3...");

            Properties properties = new Properties();
            properties.put("mail.pop3.host", credentials.getMailHost());
            properties.put("mail.pop3.port", credentials.getPortPop3());
            properties.put("mail.pop3.auth", "true");

            Session session = Session.getDefaultInstance(properties);
            store = session.getStore("pop3");
            store.connect(
                    credentials.getMailHost(),
                    credentials.getPortPop3(),
                    credentials.getMailUser(),
                    credentials.getMailPass());
            folder = store.getFolder("INBOX");
            folder.open(Folder.READ_WRITE);

            Message[] messages = folder.getMessages();
            LOGGER.info("Cantidad de mensajes: " + messages.length);

            if (messages.length == 0) {
                return;
            }

            for (int i = 0; i < messages.length; i++) {
                Message message = messages[i];
                try {
                    String from = ((InternetAddress) message.getFrom()[0]).getAddress();
                    String subject = message.getSubject();
                    String body = getTextFromMessage(message);

                    LOGGER.info("Procesando mensaje " + (i + 1) + " de " + messages.length + " de: " + from);
                    LOGGER.fine("Asunto: " + subject);
                    LOGGER.fine("Cuerpo: " + body);

                    EmailMessage emailMessage = new EmailMessage(from, subject, body);
                    applicationService.process(credentials, emailMessage);
                } catch (Exception e) {
                    LOGGER.log(Level.WARNING, "Error al procesar mensaje", e);
                } finally {
                    try {
                        message.setFlag(Flags.Flag.DELETED, true);
                        LOGGER.info("Mensaje " + (i + 1) + " marcado para eliminacion");
                    } catch (Exception e) {
                        LOGGER.log(Level.WARNING, "No se pudo marcar mensaje para eliminacion", e);
                    }
                }
            }
        } finally {
            if (folder != null && folder.isOpen()) {
                folder.close(true);
            }
            if (store != null && store.isConnected()) {
                store.close();
            }
        }
    }

    private static String getTextFromMessage(Message message) throws MessagingException, IOException {
        if (message.isMimeType("text/plain")) {
            return message.getContent().toString();
        }
        if (message.isMimeType("multipart/*")) {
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
