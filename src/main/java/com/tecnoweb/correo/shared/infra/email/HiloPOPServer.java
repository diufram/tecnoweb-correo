package com.tecnoweb.correo.shared.infra.email;

import com.tecnoweb.correo.shared.core.command.AnalizadorLexico;
import com.tecnoweb.correo.shared.core.email.EmailMessage;
import com.tecnoweb.correo.shared.infra.db.HibernateUtil;
import com.tecnoweb.correo.shared.infra.logging.AppLogger;
import jakarta.persistence.EntityManager;
import java.io.IOException;
import java.util.Properties;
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

public class HiloPOPServer {

    private static final Logger LOGGER = Logger.getLogger(HiloPOPServer.class.getName());

    private final AnalizadorLexico analizadorLexico;

    public HiloPOPServer() {
        this.analizadorLexico = new AnalizadorLexico();
    }

    public void procesar(MailCredentials credentials, EmailMessage emailMessage) {
        SMTPService smtpService = new SMTPService(credentials);

        if (!isRegisteredSender(emailMessage.getFrom())) {
            smtpService.mensajeErrorTexto(
                    emailMessage.getFrom(),
                    "Correo no autorizado. El remitente no esta registrado en el sistema."
            );
            return;
        }

        if (analizadorLexico.procesarListarProveedores(
                emailMessage.getSubject(),
                emailMessage.getBody(),
                emailMessage.getFrom(),
                credentials)) {
            return;
        }

        if (analizadorLexico.procesarCrearUsuario(
                emailMessage.getSubject(),
                emailMessage.getBody(),
                emailMessage.getFrom(),
                credentials)) {
            return;
        }

        if (analizadorLexico.procesarModificarUsuario(
                emailMessage.getSubject(),
                emailMessage.getBody(),
                emailMessage.getFrom(),
                credentials)) {
            return;
        }

        if (analizadorLexico.procesarDesactivarUsuario(
                emailMessage.getSubject(),
                emailMessage.getBody(),
                emailMessage.getFrom(),
                credentials)) {
            return;
        }

        if (analizadorLexico.procesarListarUsuarios(
                emailMessage.getSubject(),
                emailMessage.getBody(),
                emailMessage.getFrom(),
                credentials)) {
            return;
        }

        if (analizadorLexico.procesarCrearProducto(
                emailMessage.getSubject(),
                emailMessage.getBody(),
                emailMessage.getFrom(),
                credentials)) {
            return;
        }

        if (analizadorLexico.procesarModificarProducto(
                emailMessage.getSubject(),
                emailMessage.getBody(),
                emailMessage.getFrom(),
                credentials)) {
            return;
        }

        if (analizadorLexico.procesarDesactivarProducto(
                emailMessage.getSubject(),
                emailMessage.getBody(),
                emailMessage.getFrom(),
                credentials)) {
            return;
        }

        if (analizadorLexico.procesarListarProductos(
                emailMessage.getSubject(),
                emailMessage.getBody(),
                emailMessage.getFrom(),
                credentials)) {
            return;
        }

        if (analizadorLexico.procesarEnviarSolicitudCompra(
                emailMessage.getSubject(),
                emailMessage.getBody(),
                emailMessage.getFrom(),
                credentials)) {
            return;
        }

        if (analizadorLexico.procesarEnviarContraOferta(
                emailMessage.getSubject(),
                emailMessage.getBody(),
                emailMessage.getFrom(),
                credentials)) {
            return;
        }

        if (analizadorLexico.procesarAprobarSolicitudCompra(
                emailMessage.getSubject(),
                emailMessage.getBody(),
                emailMessage.getFrom(),
                credentials)) {
            return;
        }

        if (analizadorLexico.procesarRechazarSolicitudCompra(
                emailMessage.getSubject(),
                emailMessage.getBody(),
                emailMessage.getFrom(),
                credentials)) {
            return;
        }

        if (analizadorLexico.procesarComprasPendientes(
                emailMessage.getSubject(),
                emailMessage.getBody(),
                emailMessage.getFrom(),
                credentials)) {
            return;
        }

        if (analizadorLexico.procesarHistorialAuditoria(
                emailMessage.getSubject(),
                emailMessage.getBody(),
                emailMessage.getFrom(),
                credentials)) {
            return;
        }

        if (analizadorLexico.procesarPedidoCompra(
                emailMessage.getSubject(),
                emailMessage.getBody(),
                emailMessage.getFrom(),
                credentials)) {
            return;
        }

        String commandText = firstNotBlank(emailMessage.getSubject(), emailMessage.getBody());
        String normalized = normalizeCommand(commandText);
        if ("START[];".equalsIgnoreCase(normalized)) {
            smtpService.mensajeStart(emailMessage.getFrom());
            return;
        }
        if ("HELP[];".equalsIgnoreCase(normalized)) {
            smtpService.mensajeHelp(emailMessage.getFrom());
            return;
        }

        smtpService.mensajeComandoInvalido(emailMessage.getFrom(), commandText);
    }

    public void run(MailCredentials credentials) {
        try {
            processInbox(credentials);
        } catch (Exception e) {
            AppLogger.error("POP3", "Error de conexion: " + e.getMessage());
        }
    }

    private void processInbox(MailCredentials credentials) throws Exception {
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

    private boolean isRegisteredSender(String email) {
        String normalizedEmail = normalizeEmail(email);
        if (normalizedEmail.isBlank()) {
            return false;
        }

        EntityManager em = HibernateUtil.getEntityManager();
        try {
            Long count = em.createQuery(
                    "SELECT COUNT(u) FROM User u WHERE LOWER(u.email) = LOWER(:email)",
                    Long.class
            ).setParameter("email", normalizedEmail).getSingleResult();
            return count > 0;
        } finally {
            em.close();
        }
    }

    private String normalizeEmail(String email) {
        if (email == null) {
            return "";
        }

        String value = email.trim();
        int start = value.indexOf('<');
        int end = value.indexOf('>');
        if (start >= 0 && end > start) {
            value = value.substring(start + 1, end).trim();
        }
        return value.toLowerCase();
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

    private String firstNotBlank(String first, String second) {
        if (first != null && !first.isBlank()) {
            return first;
        }
        return second == null ? "" : second;
    }

    private String normalizeCommand(String commandText) {
        String normalized = commandText == null ? "" : commandText.trim();
        return normalized.endsWith(";") ? normalized : normalized + ";";
    }
}
