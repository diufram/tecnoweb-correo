package com.tecnoweb.correo.shared.infra.email;

import java.io.BufferedReader;
import java.io.DataOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.InetSocketAddress;
import java.net.Socket;
import java.net.UnknownHostException;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Base64;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

import com.tecnoweb.correo.shared.infra.logging.AppLogger;

public class SmtpSocketClient {

    private static final int SMTP_TIMEOUT_MS = 10_000;

    public enum DeliveryStatus {
        SUCCESS,
        TRANSIENT_ERROR,
        PERMANENT_ERROR
    }

    public record DeliveryResult(DeliveryStatus status, String errorMessage) {
        public static DeliveryResult success() {
            return new DeliveryResult(DeliveryStatus.SUCCESS, null);
        }

        public static DeliveryResult transientError(String errorMessage) {
            return new DeliveryResult(DeliveryStatus.TRANSIENT_ERROR, errorMessage);
        }

        public static DeliveryResult permanentError(String errorMessage) {
            return new DeliveryResult(DeliveryStatus.PERMANENT_ERROR, errorMessage);
        }

        public boolean isSuccess() {
            return status == DeliveryStatus.SUCCESS;
        }

        public boolean isPermanentError() {
            return status == DeliveryStatus.PERMANENT_ERROR;
        }
    }

    private static class SmtpPermanentException extends IOException {
        SmtpPermanentException(String message) {
            super(message);
        }
    }

    private static class SmtpSession implements AutoCloseable {
        private Socket socket;
        private BufferedReader reader;
        private DataOutputStream writer;

        void connect(String host, int port) throws IOException {
            if (host == null || host.isBlank()) {
                throw new UnknownHostException("MAIL_HOST no configurado");
            }
            socket = new Socket();
            socket.connect(new InetSocketAddress(host, port), SMTP_TIMEOUT_MS);
            socket.setSoTimeout(SMTP_TIMEOUT_MS);
            reader = new BufferedReader(new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
            writer = new DataOutputStream(socket.getOutputStream());
            readResponse();
        }

        void writeCommand(String command) throws IOException {
            writer.writeBytes(command);
            readResponse();
        }

        String readResponse() throws IOException {
            String response = reader.readLine();
            if (response == null) {
                throw new IOException("Conexion cerrada inesperadamente por el servidor SMTP");
            }
            if (response.startsWith("550") || response.startsWith("553") || response.startsWith("501")) {
                throw new SmtpPermanentException("Destinatario rechazado: " + response);
            }
            if (response.startsWith("4") || response.startsWith("5")) {
                throw new IOException("Respuesta de error del servidor SMTP: " + response);
            }
            return response;
        }

        @Override
        public void close() {
            try {
                if (writer != null) {
                    try {
                        writer.writeBytes("QUIT\r\n");
                        if (reader != null) {
                            reader.readLine();
                        }
                    } catch (IOException e) {
                        AppLogger.warning("SMTP", "No se pudo enviar QUIT: " + e.getMessage());
                    }
                    writer.close();
                }
                if (reader != null) {
                    reader.close();
                }
                if (socket != null) {
                    socket.close();
                }
            } catch (IOException e) {
                AppLogger.warning("SMTP", "Error al cerrar conexion: " + e.getMessage());
            } finally {
                writer = null;
                reader = null;
                socket = null;
            }
        }
    }

    private final MailCredentials credentials;

    public SmtpSocketClient(MailCredentials credentials) {
        this.credentials = credentials;
    }

    public DeliveryResult deliver(QueuedEmail email) {
        if (email == null) {
            return DeliveryResult.permanentError("QueuedEmail nulo");
        }
        if (email.hasInlineImage()) {
            return deliverWithInlineImage(
                    email.getRecipientEmail(),
                    email.getSubject(),
                    email.getHtmlBody(),
                    email.getInlineImageBase64(),
                    email.getInlineContentId());
        }
        return deliverStandardOrThread(
                email.getRecipientEmail(),
                email.getCcEmails(),
                email.getSubject(),
                email.getHtmlBody(),
                email.getMessageId(),
                email.getInReplyToMessageId());
    }

    public void sendEmail(String destinatario, String asunto, String cuerpo) {
        deliverStandardOrThread(destinatario, List.of(), asunto, cuerpo, null, null);
    }

    public boolean sendEmailWithMessageId(String destinatario, String asunto, String cuerpo, String messageId) {
        return deliverStandardOrThread(destinatario, List.of(), asunto, cuerpo, messageId, null).isSuccess();
    }

    public boolean sendEmailWithMessageId(
            String destinatario,
            List<String> ccDestinatarios,
            String asunto,
            String cuerpo,
            String messageId) {
        return deliverStandardOrThread(destinatario, ccDestinatarios, asunto, cuerpo, messageId, null).isSuccess();
    }

    public boolean sendEmailInThread(
            String destinatario,
            List<String> ccDestinatarios,
            String asunto,
            String cuerpo,
            String messageId,
            String inReplyToMessageId) {
        return deliverStandardOrThread(
                destinatario, ccDestinatarios, asunto, cuerpo, messageId, inReplyToMessageId).isSuccess();
    }

    public void sendEmailWithInlineImage(
            String destinatario,
            String asunto,
            String cuerpo,
            String imageBase64,
            String contentId) {
        deliverWithInlineImage(destinatario, asunto, cuerpo, imageBase64, contentId);
    }

    private DeliveryResult deliverStandardOrThread(
            String destinatario,
            List<String> ccDestinatarios,
            String asunto,
            String cuerpo,
            String messageId,
            String inReplyToMessageId) {
        if (credentials == null) {
            return DeliveryResult.transientError("Credenciales SMTP no inicializadas");
        }
        long startedAt = System.currentTimeMillis();
        List<String> cleanCc = sanitizeCcRecipients(destinatario, ccDestinatarios);
        try (SmtpSession session = new SmtpSession()) {
            session.connect(credentials.getMailHost(), credentials.getPortSmtp());
            session.writeCommand("HELO " + credentials.getMailHost() + "\r\n");
            session.writeCommand("MAIL FROM:<" + credentials.getMailEmail() + ">\r\n");
            session.writeCommand("RCPT TO:<" + destinatario + ">\r\n");
            for (String cc : cleanCc) {
                session.writeCommand("RCPT TO:<" + cc + ">\r\n");
            }
            sendData(session, destinatario, cleanCc, asunto, cuerpo, messageId, inReplyToMessageId);
            String ccLog = cleanCc.isEmpty() ? "" : " (CC: " + String.join(", ", cleanCc) + ")";
            AppLogger.info("SMTP", "Correo enviado a " + destinatario + ccLog + " en " + elapsed(startedAt) + "ms");
            return DeliveryResult.success();
        } catch (SmtpPermanentException e) {
            AppLogger.error("SMTP", "Error permanente al enviar correo a " + destinatario + ": " + e.getMessage());
            return DeliveryResult.permanentError(e.getMessage());
        } catch (UnknownHostException e) {
            String msg = "No se pudo conectar con el servidor: " + credentials.getMailHost();
            AppLogger.error("SMTP", msg);
            return DeliveryResult.transientError(msg);
        } catch (IOException e) {
            String msg = e.getMessage() != null ? e.getMessage() : e.getClass().getSimpleName();
            AppLogger.error("SMTP", "Error al enviar correo a " + destinatario + ": " + msg);
            return DeliveryResult.transientError(msg);
        }
    }

    private DeliveryResult deliverWithInlineImage(
            String destinatario,
            String asunto,
            String cuerpo,
            String imageBase64,
            String contentId) {
        if (credentials == null) {
            return DeliveryResult.transientError("Credenciales SMTP no inicializadas");
        }
        long startedAt = System.currentTimeMillis();
        try (SmtpSession session = new SmtpSession()) {
            session.connect(credentials.getMailHost(), credentials.getPortSmtp());
            session.writeCommand("HELO " + credentials.getMailHost() + "\r\n");
            session.writeCommand("MAIL FROM:<" + credentials.getMailEmail() + ">\r\n");
            session.writeCommand("RCPT TO:<" + destinatario + ">\r\n");
            sendDataWithInlineImage(session, asunto, cuerpo, imageBase64, contentId);
            AppLogger.info("SMTP", "Correo con imagen enviado a " + destinatario + " en " + elapsed(startedAt) + "ms");
            return DeliveryResult.success();
        } catch (SmtpPermanentException e) {
            AppLogger.error("SMTP", "Error permanente al enviar correo a " + destinatario + ": " + e.getMessage());
            return DeliveryResult.permanentError(e.getMessage());
        } catch (UnknownHostException e) {
            String msg = "No se pudo conectar con el servidor: " + credentials.getMailHost();
            AppLogger.error("SMTP", msg);
            return DeliveryResult.transientError(msg);
        } catch (IOException e) {
            String msg = e.getMessage() != null ? e.getMessage() : e.getClass().getSimpleName();
            AppLogger.error("SMTP", "Error al enviar correo a " + destinatario + ": " + msg);
            return DeliveryResult.transientError(msg);
        }
    }

    private List<String> sanitizeCcRecipients(String primaryRecipient, List<String> rawCc) {
        if (rawCc == null || rawCc.isEmpty()) {
            return List.of();
        }
        String primaryNormalized = primaryRecipient == null ? "" : primaryRecipient.trim().toLowerCase();
        Set<String> seen = new LinkedHashSet<>();
        List<String> result = new ArrayList<>();
        for (String email : rawCc) {
            if (email == null || email.isBlank()) {
                continue;
            }
            String trimmed = email.trim();
            String normalized = trimmed.toLowerCase();
            if (!normalized.equals(primaryNormalized) && seen.add(normalized)) {
                result.add(trimmed);
            }
        }
        return result;
    }

    private void sendData(
            SmtpSession session,
            String destinatario,
            List<String> ccDestinatarios,
            String asunto,
            String cuerpo,
            String messageId,
            String inReplyToMessageId) throws IOException {
        session.writeCommand("DATA\r\n");

        StringBuilder message = new StringBuilder();
        if (credentials != null && credentials.getMailEmail() != null && !credentials.getMailEmail().isBlank()) {
            message.append("From: <").append(credentials.getMailEmail().trim()).append(">\r\n");
        }
        if (destinatario != null && !destinatario.isBlank()) {
            message.append("To: <").append(destinatario.trim()).append(">\r\n");
        }
        if (ccDestinatarios != null && !ccDestinatarios.isEmpty()) {
            String ccHeader = ccDestinatarios.stream()
                    .map(email -> "<" + email + ">")
                    .reduce((a, b) -> a + ", " + b)
                    .orElse("");
            if (!ccHeader.isBlank()) {
                message.append("Cc: ").append(ccHeader).append("\r\n");
            }
        }
        message.append("MIME-Version: 1.0\r\n");
        message.append("Content-Type: text/html; charset=utf-8\r\n");
        message.append("Content-Transfer-Encoding: base64\r\n");
        if (messageId != null && !messageId.isBlank()) {
            message.append("Message-ID: ").append(messageId.trim()).append("\r\n");
        }
        if (inReplyToMessageId != null && !inReplyToMessageId.isBlank()) {
            String cleanRef = inReplyToMessageId.trim();
            message.append("In-Reply-To: ").append(cleanRef).append("\r\n");
            message.append("References: ").append(cleanRef).append("\r\n");
        }
        message.append("Subject: ").append(asunto).append("\r\n");
        message.append("\r\n");
        message.append(encodeMimeBase64(cuerpo.getBytes(StandardCharsets.UTF_8)));
        message.append("\r\n.\r\n");

        session.writeCommand(message.toString());
    }

    private void sendDataWithInlineImage(
            SmtpSession session,
            String asunto,
            String cuerpo,
            String imageBase64,
            String contentId) throws IOException {
        session.writeCommand("DATA\r\n");

        String boundary = "----=_TecnoWebCorreo_" + System.currentTimeMillis();
        String cleanBase64 = imageBase64 == null ? "" : imageBase64.replaceAll("\\s", "");
        byte[] imageBytes = Base64.getDecoder().decode(cleanBase64);
        String encodedImage = encodeMimeBase64(imageBytes);

        StringBuilder message = new StringBuilder();
        message.append("MIME-Version: 1.0\r\n");
        message.append("Subject: ").append(asunto).append("\r\n");
        message.append("Content-Type: multipart/related; boundary=\"").append(boundary).append("\"\r\n");
        message.append("\r\n");

        message.append("--").append(boundary).append("\r\n");
        message.append("Content-Type: text/html; charset=utf-8\r\n");
        message.append("Content-Transfer-Encoding: base64\r\n");
        message.append("\r\n");
        message.append(encodeMimeBase64(cuerpo.getBytes(StandardCharsets.UTF_8))).append("\r\n");

        message.append("--").append(boundary).append("\r\n");
        message.append("Content-Type: image/png; name=\"qr.png\"\r\n");
        message.append("Content-Transfer-Encoding: base64\r\n");
        message.append("Content-ID: <").append(contentId).append(">\r\n");
        message.append("Content-Disposition: inline; filename=\"qr.png\"\r\n");
        message.append("\r\n");
        message.append(encodedImage).append("\r\n");
        message.append("--").append(boundary).append("--\r\n");
        message.append(".\r\n");

        session.writeCommand(message.toString());
    }

    private String encodeMimeBase64(byte[] bytes) {
        return Base64.getMimeEncoder(76, "\r\n".getBytes(StandardCharsets.US_ASCII)).encodeToString(bytes);
    }

    private long elapsed(long startedAt) {
        return System.currentTimeMillis() - startedAt;
    }
}
