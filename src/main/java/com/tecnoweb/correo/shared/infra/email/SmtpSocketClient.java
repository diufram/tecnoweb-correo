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

    private final MailCredentials credentials;
    private Socket socket;
    private BufferedReader reader;
    private DataOutputStream writer;

    public SmtpSocketClient(MailCredentials credentials) {
        this.credentials = credentials;
    }

    public void sendEmail(String destinatario, String asunto, String cuerpo) {
        sendEmailInternal(destinatario, List.of(), asunto, cuerpo, null, null);
    }

    public boolean sendEmailWithMessageId(String destinatario, String asunto, String cuerpo, String messageId) {
        return sendEmailInternal(destinatario, List.of(), asunto, cuerpo, messageId, null);
    }

    public boolean sendEmailWithMessageId(
            String destinatario,
            List<String> ccDestinatarios,
            String asunto,
            String cuerpo,
            String messageId) {
        return sendEmailInternal(destinatario, ccDestinatarios, asunto, cuerpo, messageId, null);
    }

    public boolean sendEmailInThread(
            String destinatario,
            List<String> ccDestinatarios,
            String asunto,
            String cuerpo,
            String messageId,
            String inReplyToMessageId) {
        return sendEmailInternal(destinatario, ccDestinatarios, asunto, cuerpo, messageId, inReplyToMessageId);
    }

    private boolean sendEmailInternal(
            String destinatario,
            List<String> ccDestinatarios,
            String asunto,
            String cuerpo,
            String messageId,
            String inReplyToMessageId) {
        long startedAt = System.currentTimeMillis();
        List<String> cleanCc = sanitizeCcRecipients(destinatario, ccDestinatarios);
        try {
            connect();
            sendHELO();
            sendMailFrom();
            sendRcptTo(destinatario);
            for (String cc : cleanCc) {
                sendRcptTo(cc);
            }
            sendData(destinatario, cleanCc, asunto, cuerpo, messageId, inReplyToMessageId);
            String ccLog = cleanCc.isEmpty() ? "" : " (CC: " + String.join(", ", cleanCc) + ")";
            AppLogger.info("SMTP", "Correo enviado a " + destinatario + ccLog + " en " + elapsed(startedAt) + "ms");
            return true;
        } catch (UnknownHostException e) {
            AppLogger.error("SMTP", "No se pudo conectar con el servidor: " + credentials.getMailHost());
            return false;
        } catch (IOException e) {
            AppLogger.error("SMTP", "Error al enviar correo a " + destinatario + ": " + e.getMessage());
            return false;
        } finally {
            disconnect();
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

    public void sendEmailWithInlineImage(String destinatario, String asunto, String cuerpo, String imageBase64, String contentId) {
        long startedAt = System.currentTimeMillis();
        try {
            connect();
            sendHELO();
            sendMailFrom();
            sendRcptTo(destinatario);
            sendDataWithInlineImage(asunto, cuerpo, imageBase64, contentId);
            AppLogger.info("SMTP", "Correo con imagen enviado a " + destinatario + " en " + elapsed(startedAt) + "ms");
        } catch (UnknownHostException e) {
            AppLogger.error("SMTP", "No se pudo conectar con el servidor: " + credentials.getMailHost());
        } catch (IOException e) {
            AppLogger.error("SMTP", "Error al enviar correo a " + destinatario + ": " + e.getMessage());
        } finally {
            disconnect();
        }
    }

    private void connect() throws UnknownHostException, IOException {
        socket = new Socket();
        socket.connect(new InetSocketAddress(credentials.getMailHost(), credentials.getPortSmtp()), SMTP_TIMEOUT_MS);
        socket.setSoTimeout(SMTP_TIMEOUT_MS);
        reader = new BufferedReader(new InputStreamReader(socket.getInputStream()));
        writer = new DataOutputStream(socket.getOutputStream());
        readResponse();
    }

    private void sendHELO() throws IOException {
        String command = "HELO " + credentials.getMailHost() + "\r\n";
        writer.writeBytes(command);
        readResponse();
    }

    private void sendMailFrom() throws IOException {
        String command = "MAIL FROM:<" + credentials.getMailEmail() + ">\r\n";
        writer.writeBytes(command);
        readResponse();
    }

    private void sendRcptTo(String destinatario) throws IOException {
        String command = "RCPT TO:<" + destinatario + ">\r\n";
        writer.writeBytes(command);
        String response = readResponse();
        if (response != null && response.startsWith("550")) {
            throw new IOException("Destinatario rechazado: " + response);
        }
    }

    private void sendData(
            String destinatario,
            List<String> ccDestinatarios,
            String asunto,
            String cuerpo,
            String messageId,
            String inReplyToMessageId) throws IOException {
        String command = "DATA\r\n";
        writer.writeBytes(command);
        readResponse();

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

        writer.writeBytes(message.toString());
        readResponse();
    }

    private void sendDataWithInlineImage(String asunto, String cuerpo, String imageBase64, String contentId) throws IOException {
        String command = "DATA\r\n";
        writer.writeBytes(command);
        readResponse();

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

        writer.writeBytes(message.toString());
        readResponse();
    }

    private String readResponse() throws IOException {
        String response = reader.readLine();
        if (response != null && (response.startsWith("550") || response.startsWith("553"))) {
            throw new IOException("Destinatario rechazado: " + response);
        }
        return response;
    }

    private String encodeMimeBase64(byte[] bytes) {
        return Base64.getMimeEncoder(76, "\r\n".getBytes(StandardCharsets.US_ASCII)).encodeToString(bytes);
    }

    private void disconnect() {
        try {
            if (writer != null) {
                try {
                    writer.writeBytes("QUIT\r\n");
                    readResponse();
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

    private long elapsed(long startedAt) {
        return System.currentTimeMillis() - startedAt;
    }
}
