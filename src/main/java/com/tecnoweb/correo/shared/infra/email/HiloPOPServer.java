package com.tecnoweb.correo.shared.infra.email;

import com.tecnoweb.correo.shared.core.command.AnalizadorLexico;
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

    public void textoCuerpo(String emailTexto) {
        analizadorLexico.procesar(emailTexto);
    }

    public void run() {
        try {
            processInbox();
        } catch (Exception e) {
            AppLogger.error("POP3", "Error de conexion: " + e.getMessage());
        }
    }

    private void processInbox() throws Exception {
        Folder folder = null;
        javax.mail.Store store = null;
        try {
            javax.mail.Session session = javax.mail.Session.getInstance(new java.util.Properties());
            store = session.getStore("pop3");
            store.connect(
                    new MailCredentials().getMailHost(),
                    new MailCredentials().getPortPop3(),
                    new MailCredentials().getMailUser(),
                    new MailCredentials().getMailPass());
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

                    String emailTexto = buildEmailTexto(subject, body, from);
                    boolean aceptado = analizadorLexico.procesar(emailTexto);

                    message.setFlag(Flags.Flag.DELETED, true);
                    if (aceptado) {
                        AppLogger.success("POP3", "Mensaje procesado: " + from);
                        AppLogger.incrementCounter("pop3_processed");
                    } else {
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

    private String buildEmailTexto(String subject, String body, String from) {
        StringBuilder builder = new StringBuilder();
        if (from != null && !from.isBlank()) {
            builder.append(from.trim()).append("\n");
        }
        if (subject != null && !subject.isBlank()) {
            builder.append(subject.trim());
        }
        if (body != null && !body.isBlank()) {
            if (builder.length() > 0) {
                builder.append("\n");
            }
            builder.append(body.trim());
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
