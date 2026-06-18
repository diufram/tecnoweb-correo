package com.tecnoweb.correo.shared.infra.email;

import com.tecnoweb.correo.shared.core.application.EmailCommandApplicationService;
import com.tecnoweb.correo.shared.core.email.EmailMessage;
import com.tecnoweb.correo.shared.infra.logging.AppLogger;
import java.io.IOException;
import java.util.Properties;
import javax.mail.BodyPart;
import javax.mail.Flags;
import javax.mail.Folder;
import javax.mail.Message;
import javax.mail.MessagingException;
import javax.mail.Multipart;
import javax.mail.Session;
import javax.mail.Store;
import javax.mail.internet.InternetAddress;

public class Pop3Handler implements Runnable {

    private final MailCredentials credentials;
    private final MessageQueue messageQueue;
    private final EmailCommandApplicationService applicationService;

    public Pop3Handler(MailCredentials credentials, MessageQueue messageQueue) {
        this.credentials = credentials;
        this.messageQueue = messageQueue;
        this.applicationService = new EmailCommandApplicationService();
    }

    @Override
    public void run() {
        try {
            processInbox();
        } catch (Exception e) {
            AppLogger.error("POP3", "Error de conexion: " + e.getMessage());
        }
    }

    private void processInbox() throws Exception {
        Store store = null;
        Folder folder = null;
        try {
            Properties properties = new Properties();
            properties.put("mail.pop3.host", credentials.getMailHost());
            properties.put("mail.pop3.port", credentials.getPortPop3());
            properties.put("mail.pop3.auth", "true");

            Session session = Session.getInstance(properties);
            store = session.getStore("pop3");
            store.connect(
                credentials.getMailHost(),
                credentials.getPortPop3(),
                credentials.getMailUser(),
                credentials.getMailPass()
            );
            folder = store.getFolder("INBOX");
            folder.open(Folder.READ_WRITE);

            Message[] messages = folder.getMessages();

            for (Message message : messages) {
                if (message.isSet(Flags.Flag.SEEN)) {
                    continue;
                }
                try {
                    String from = ((InternetAddress) message.getFrom()[0]).getAddress();
                    String subject = message.getSubject();
                    String body = getTextFromMessage(message);

                    AppLogger.info("POP3", "Mensaje recibido de " + from + " | Asunto: " + subject);

                    EmailMessage emailMessage = new EmailMessage(from, subject, body);
                    boolean accepted = applicationService.process(credentials, emailMessage);

                    message.setFlag(Flags.Flag.DELETED, true);
                    if (accepted) {
                        AppLogger.success("POP3", "Mensaje procesado: " + from);
                        AppLogger.incrementCounter("pop3_processed");
                    } else {
                        AppLogger.warning("POP3", "Mensaje rechazado por remitente no autorizado: " + from);
                        AppLogger.incrementCounter("pop3_rejected");
                    }
                } catch (Exception e) {
                    AppLogger.error("POP3", "Error al procesar mensaje: " + e.getMessage());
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

    private String getTextFromMessage(Message message) throws MessagingException, IOException {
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
