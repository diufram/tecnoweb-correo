package com.tecnoweb.correo.core.email;

import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

/**
 * In-memory representation of an outgoing email waiting in the {@link SmtpFifoQueue}.
 * Covers command responses, help/error messages, ticket thread emails, and assignment notifications.
 */
public class CorreoSaliente {

    private static final AtomicLong SEQUENCE_GENERATOR = new AtomicLong(1L);

    private final long sequenceId;
    private final String recipientEmail;
    private final List<String> ccEmails;
    private final String asunto;
    private final String htmlBody;
    private final String idMensaje;
    private final String inReplyToMessageId;
    private final String inlineImageBase64;
    private final String inlineContentId;
    private final LocalDateTime enqueuedAt;
    private final AtomicInteger attempts = new AtomicInteger(0);
    private volatile String lastError;

    public CorreoSaliente(
            String recipientEmail,
            List<String> ccEmails,
            String asunto,
            String htmlBody,
            String idMensaje,
            String inReplyToMessageId,
            String inlineImageBase64,
            String inlineContentId) {
        this.sequenceId = SEQUENCE_GENERATOR.getAndIncrement();
        this.recipientEmail = recipientEmail;
        this.ccEmails = (ccEmails == null || ccEmails.isEmpty()) ? List.of() : List.copyOf(ccEmails);
        this.asunto = asunto;
        this.htmlBody = htmlBody;
        this.idMensaje = idMensaje;
        this.inReplyToMessageId = inReplyToMessageId;
        this.inlineImageBase64 = inlineImageBase64;
        this.inlineContentId = inlineContentId;
        this.enqueuedAt = LocalDateTime.now();
    }

    public static CorreoSaliente estandar(String recipientEmail, String asunto, String htmlBody) {
        return new CorreoSaliente(recipientEmail, List.of(), asunto, htmlBody, null, null, null, null);
    }

    public static CorreoSaliente conIdMensaje(
            String recipientEmail,
            List<String> ccEmails,
            String asunto,
            String htmlBody,
            String idMensaje) {
        return new CorreoSaliente(recipientEmail, ccEmails, asunto, htmlBody, idMensaje, null, null, null);
    }

    public static CorreoSaliente enHilo(
            String recipientEmail,
            List<String> ccEmails,
            String asunto,
            String htmlBody,
            String idMensaje,
            String inReplyToMessageId) {
        return new CorreoSaliente(
                recipientEmail,
                ccEmails,
                asunto,
                htmlBody,
                idMensaje,
                inReplyToMessageId,
                null,
                null);
    }

    public static CorreoSaliente conImagenEnLinea(
            String recipientEmail,
            String asunto,
            String htmlBody,
            String inlineImageBase64,
            String inlineContentId) {
        return new CorreoSaliente(
                recipientEmail,
                List.of(),
                asunto,
                htmlBody,
                null,
                null,
                inlineImageBase64,
                inlineContentId);
    }

    public long getIdSecuencia() {
        return sequenceId;
    }

    public String getCorreoDestinatario() {
        return recipientEmail;
    }

    public List<String> getCorreosCopia() {
        return ccEmails;
    }

    public String getAsunto() {
        return asunto;
    }

    public String getCuerpoHtml() {
        return htmlBody;
    }

    public String getIdMensaje() {
        return idMensaje;
    }

    public String getIdMensajeRespondido() {
        return inReplyToMessageId;
    }

    public String getImagenEnLineaBase64() {
        return inlineImageBase64;
    }

    public String getIdContenidoEnLinea() {
        return inlineContentId;
    }

    public boolean tieneImagenEnLinea() {
        return inlineImageBase64 != null && !inlineImageBase64.isBlank()
                && inlineContentId != null && !inlineContentId.isBlank();
    }

    public LocalDateTime getFechaCreacion() {
        return enqueuedAt;
    }

    public int incrementarIntentos() {
        return attempts.incrementAndGet();
    }

    public int getIntentos() {
        return attempts.get();
    }

    public String getUltimoError() {
        return lastError;
    }

    public void setUltimoError(String lastError) {
        this.lastError = lastError;
    }
}
