package com.tecnoweb.correo.shared.infra.email;

import java.time.LocalDateTime;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicLong;

/**
 * In-memory representation of an outgoing email waiting in the {@link SmtpFifoQueue}.
 * Covers command responses, help/error messages, ticket thread emails, and assignment notifications.
 */
public class QueuedEmail {

    private static final AtomicLong SEQUENCE_GENERATOR = new AtomicLong(1L);

    private final long sequenceId;
    private final String recipientEmail;
    private final List<String> ccEmails;
    private final String subject;
    private final String htmlBody;
    private final String messageId;
    private final String inReplyToMessageId;
    private final String inlineImageBase64;
    private final String inlineContentId;
    private final LocalDateTime enqueuedAt;
    private final AtomicInteger attempts = new AtomicInteger(0);
    private volatile String lastError;

    public QueuedEmail(
            String recipientEmail,
            List<String> ccEmails,
            String subject,
            String htmlBody,
            String messageId,
            String inReplyToMessageId,
            String inlineImageBase64,
            String inlineContentId) {
        this.sequenceId = SEQUENCE_GENERATOR.getAndIncrement();
        this.recipientEmail = recipientEmail;
        this.ccEmails = (ccEmails == null || ccEmails.isEmpty()) ? List.of() : List.copyOf(ccEmails);
        this.subject = subject;
        this.htmlBody = htmlBody;
        this.messageId = messageId;
        this.inReplyToMessageId = inReplyToMessageId;
        this.inlineImageBase64 = inlineImageBase64;
        this.inlineContentId = inlineContentId;
        this.enqueuedAt = LocalDateTime.now();
    }

    public static QueuedEmail standard(String recipientEmail, String subject, String htmlBody) {
        return new QueuedEmail(recipientEmail, List.of(), subject, htmlBody, null, null, null, null);
    }

    public static QueuedEmail withMessageId(
            String recipientEmail,
            List<String> ccEmails,
            String subject,
            String htmlBody,
            String messageId) {
        return new QueuedEmail(recipientEmail, ccEmails, subject, htmlBody, messageId, null, null, null);
    }

    public static QueuedEmail inThread(
            String recipientEmail,
            List<String> ccEmails,
            String subject,
            String htmlBody,
            String messageId,
            String inReplyToMessageId) {
        return new QueuedEmail(
                recipientEmail,
                ccEmails,
                subject,
                htmlBody,
                messageId,
                inReplyToMessageId,
                null,
                null);
    }

    public static QueuedEmail withInlineImage(
            String recipientEmail,
            String subject,
            String htmlBody,
            String inlineImageBase64,
            String inlineContentId) {
        return new QueuedEmail(
                recipientEmail,
                List.of(),
                subject,
                htmlBody,
                null,
                null,
                inlineImageBase64,
                inlineContentId);
    }

    public long getSequenceId() {
        return sequenceId;
    }

    public String getRecipientEmail() {
        return recipientEmail;
    }

    public List<String> getCcEmails() {
        return ccEmails;
    }

    public String getSubject() {
        return subject;
    }

    public String getHtmlBody() {
        return htmlBody;
    }

    public String getMessageId() {
        return messageId;
    }

    public String getInReplyToMessageId() {
        return inReplyToMessageId;
    }

    public String getInlineImageBase64() {
        return inlineImageBase64;
    }

    public String getInlineContentId() {
        return inlineContentId;
    }

    public boolean hasInlineImage() {
        return inlineImageBase64 != null && !inlineImageBase64.isBlank()
                && inlineContentId != null && !inlineContentId.isBlank();
    }

    public LocalDateTime getEnqueuedAt() {
        return enqueuedAt;
    }

    public int incrementAttempts() {
        return attempts.incrementAndGet();
    }

    public int getAttempts() {
        return attempts.get();
    }

    public String getLastError() {
        return lastError;
    }

    public void setLastError(String lastError) {
        this.lastError = lastError;
    }
}
