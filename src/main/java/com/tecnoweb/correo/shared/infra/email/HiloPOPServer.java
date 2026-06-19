package com.tecnoweb.correo.shared.infra.email;

import com.tecnoweb.correo.shared.core.command.AnalizadorLexico;
import com.tecnoweb.correo.shared.infra.logging.AppLogger;
import java.io.IOException;
import java.util.Properties;
import javax.mail.BodyPart;
import javax.mail.Flags;
import javax.mail.Folder;
import javax.mail.Message;
import javax.mail.MessagingException;
import javax.mail.Multipart;
import javax.mail.internet.InternetAddress;

public class HiloPOPServer {

    private static final int POP3_TIMEOUT_MS = 10_000;

    private final AnalizadorLexico analizadorLexico;
    private final MailCredentials credentials;

    public HiloPOPServer() {
        this.analizadorLexico = new AnalizadorLexico();
        this.credentials = new MailCredentials();
    }

    public void run() {
        try {
            procesar();
        } catch (Exception e) {
            AppLogger.error("POP3", "Error de conexion: " + e.getMessage());
        }
    }

    private void procesar() throws Exception {
        long startedAt = System.currentTimeMillis();
        Folder folder = null;
        javax.mail.Store store = null;
        try {
            Properties props = new Properties();
            props.put("mail.pop3.connectiontimeout", String.valueOf(POP3_TIMEOUT_MS));
            props.put("mail.pop3.timeout", String.valueOf(POP3_TIMEOUT_MS));
            props.put("mail.pop3.writetimeout", String.valueOf(POP3_TIMEOUT_MS));

            javax.mail.Session session = javax.mail.Session.getInstance(props);
            store = session.getStore("pop3");
            long connectStartedAt = System.currentTimeMillis();
            store.connect(
                    credentials.getMailHost(),
                    credentials.getPortPop3(),
                    credentials.getMailUser(),
                    credentials.getMailPass());
            AppLogger.info("POP3", "Conexion establecida en " + elapsed(connectStartedAt) + "ms");

            folder = store.getFolder("INBOX");
            folder.open(Folder.READ_WRITE);

            long fetchStartedAt = System.currentTimeMillis();
            Message[] messages = folder.getMessages();
            AppLogger.info("POP3", "Mensajes obtenidos: " + messages.length + " en " + elapsed(fetchStartedAt) + "ms");

            for (Message message : messages) {
                if (message.isSet(Flags.Flag.SEEN)) {
                    continue;
                }
                try {
                    long messageStartedAt = System.currentTimeMillis();
                    String from = ((InternetAddress) message.getFrom()[0]).getAddress();
                    String subject = message.getSubject();
                    String body = getTextFromMessage(message);

                    AppLogger.info("POP3", "Mensaje recibido de " + from + " | Asunto: " + subject);

                    String emailTexto = buildEmailTexto(subject, body, from);
                    boolean aceptado = analizadorLexico.textoCuerpo(emailTexto);

                    message.setFlag(Flags.Flag.DELETED, true);
                    if (aceptado) {
                        AppLogger.success("POP3", "Mensaje procesado: " + from + " en " + elapsed(messageStartedAt) + "ms");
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
            AppLogger.info("POP3", "Ciclo finalizado en " + elapsed(startedAt) + "ms");
        }
    }

    private long elapsed(long startedAt) {
        return System.currentTimeMillis() - startedAt;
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
