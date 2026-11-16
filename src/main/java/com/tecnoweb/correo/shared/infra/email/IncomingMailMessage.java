package com.tecnoweb.correo.shared.infra.email;

import java.util.List;

/**
 * Immutable representation of an incoming email parsed from POP3, including
 * RFC 5322 thread headers, body text, and extracted attachments.
 */
public record IncomingMailMessage(
        String senderEmail,
        String senderName,
        String subject,
        String messageId,
        List<String> replyReferenceIds,
        String bodyText,
        List<IncomingAttachment> attachments) {
    public IncomingMailMessage {
        replyReferenceIds = replyReferenceIds == null ? List.of() : List.copyOf(replyReferenceIds);
        attachments = attachments == null ? List.of() : List.copyOf(attachments);
    }
}
