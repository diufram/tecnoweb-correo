package com.tecnoweb.correo.shared.infra.email;

import com.tecnoweb.correo.shared.core.command.AnalizadorLexico;
import com.tecnoweb.correo.shared.core.email.EmailMessage;
import com.tecnoweb.correo.shared.infra.logging.AppLogger;
import java.io.IOException;
import javax.mail.BodyPart;
import javax.mail.Flags;
import javax.mail.Folder;
import javax.mail.Message;
import javax.mail.MessagingException;
import javax.mail.Multipart;
import javax.mail.internet.InternetAddress;

public class HiloPOPServer {

    private final AnalizadorLexico analizadorLexico;

    public HiloPOPServer() {
        this.analizadorLexico = new AnalizadorLexico();
    }

    public void procesar(MailCredentials credentials, EmailMessage emailMessage) {
        String emailTexto = buildEmailTexto(emailMessage);
        analizadorLexico.procesar(emailTexto, emailMessage.getFrom(), credentials);
    }

    public void run(MailCredentials credentials) {
        try {
            processInbox(credentials);
        } catch (Exception e) {
            AppLogger.error("POP3", "Error de conexion: " + e.getMessage());
        }
    }

    private void processInbox(MailCredentials credentials) throws Exception {
        Folder folder = null;
        javax.mail.Store store = null;
        try {
            javax.mail.Session session = javax.mail.Session.getInstance(new java.util.Properties());
            store = session.getStore("pop3");
            store.connect(
                    credentials.getMailHost(),
                    credentials.getPortPop3(),
                    credentials.getMailUser(),
                    credentials.getMailPass());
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
                    procesar(credentials, emailMessage);

                    message.setFlag(Flags.Flag.DELETED, true);
                    AppLogger.success("POP3", "Mensaje procesado: " + from);
                    AppLogger.incrementCounter("pop3_processed");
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

    private String buildEmailTexto(EmailMessage emailMessage) {
        StringBuilder builder = new StringBuilder();
        if (emailMessage.getSubject() != null && !emailMessage.getSubject().isBlank()) {
            builder.append(emailMessage.getSubject().trim());
        }
        if (emailMessage.getBody() != null && !emailMessage.getBody().isBlank()) {
            if (builder.length() > 0) {
                builder.append("\n");
            }
            builder.append(emailMessage.getBody().trim());
        }
        return builder.toString();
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
