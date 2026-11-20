package com.tecnoweb.correo.shared.infra.email;

import java.io.IOException;
import java.io.InputStream;
import java.io.UnsupportedEncodingException;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Properties;
import java.util.Set;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import javax.mail.Address;
import javax.mail.Flags;
import javax.mail.Folder;
import javax.mail.Message;
import javax.mail.MessagingException;
import javax.mail.Multipart;
import javax.mail.Part;
import javax.mail.Session;
import javax.mail.Store;
import javax.mail.internet.InternetAddress;
import javax.mail.internet.MimeUtility;

import com.tecnoweb.correo.shared.core.command.LexicalAnalyzer;
import com.tecnoweb.correo.shared.infra.logging.AppLogger;

/**
 * Background POP3 polling listener that extracts the UTF-8 decoded Subject of
 * incoming emails,
 * delegates command processing to {@link LexicalAnalyzer}, and deletes
 * processed messages.
 */
public class Pop3MailListener implements Runnable {

    private static final String LOG_SOURCE = "POP3";
    private static final Pattern MESSAGE_ID_TOKEN_PATTERN = Pattern.compile("<[^>\\s]+>");

    private final MailCredentials credentials;
    private final LexicalAnalyzer lexicalAnalyzer;
    private final AtomicBoolean polling = new AtomicBoolean(false);

    public Pop3MailListener() {
        this(new MailCredentials(), new LexicalAnalyzer());
    }

    public Pop3MailListener(MailCredentials credentials, LexicalAnalyzer lexicalAnalyzer) {
        this.credentials = credentials;
        this.lexicalAnalyzer = lexicalAnalyzer;
    }

    @Override
    public void run() {
        if (!polling.compareAndSet(false, true)) {
            return;
        }

        Store store = null;
        Folder inbox = null;
        try {
            Session session = Session.getInstance(buildPop3Properties());
            store = session.getStore("pop3");
            store.connect(
                    credentials.getMailHost(),
                    credentials.getPortPop3(),
                    credentials.getMailUser(),
                    credentials.getMailPass());

            inbox = store.getFolder("INBOX");
            inbox.open(Folder.READ_WRITE);

            Message[] messages = inbox.getMessages();
            if (messages.length == 0) {
                return;
            }

            AppLogger.info(LOG_SOURCE, "Processing " + messages.length + " incoming message(s)");
            for (Message message : messages) {
                processSingleMessage(message);
            }
        } catch (Exception ex) {
            AppLogger.error(LOG_SOURCE, "POP3 polling error: " + ex.getMessage(), ex);
        } finally {
            closeQuietly(inbox, store);
            polling.set(false);
        }
    }

    private void processSingleMessage(Message message) {
        try {
            IncomingMailMessage incomingMail = extractIncomingMail(message);

            AppLogger.info(LOG_SOURCE, "Received email from " + incomingMail.senderEmail()
                    + " | Subject: " + incomingMail.subject()
                    + " | Attachments: " + incomingMail.attachments().size());
            lexicalAnalyzer.processIncomingMail(incomingMail);
        } catch (Exception ex) {
            AppLogger.error(LOG_SOURCE, "Failed to process message: " + ex.getMessage(), ex);
        } finally {
            markAsDeleted(message);
        }
    }

    IncomingMailMessage extractIncomingMail(Message message) throws MessagingException, IOException {
        String senderEmail = extractSenderEmail(message);
        String senderName = extractSenderName(message);
        String subject = extractDecodedSubject(message);
        String messageId = firstHeader(message, "Message-ID");
        List<String> replyReferenceIds = extractReplyReferenceIds(message);

        StringBuilder plainTextBody = new StringBuilder();
        StringBuilder htmlBody = new StringBuilder();
        List<IncomingAttachment> attachments = new ArrayList<>();
        extractContentRecursively(message, plainTextBody, htmlBody, attachments);

        String bodyText = !plainTextBody.isEmpty()
                ? plainTextBody.toString().trim()
                : stripHtml(htmlBody.toString()).trim();

        return new IncomingMailMessage(
                senderEmail,
                senderName,
                subject,
                messageId,
                replyReferenceIds,
                bodyText,
                attachments);
    }

    private void markAsDeleted(Message message) {
        try {
            message.setFlag(Flags.Flag.DELETED, true);
        } catch (MessagingException ex) {
            AppLogger.warning(LOG_SOURCE, "Could not mark message as deleted: " + ex.getMessage());
        }
    }

    private String extractSenderEmail(Message message) throws MessagingException {
        Address[] fromAddresses = message.getFrom();
        if (fromAddresses == null || fromAddresses.length == 0) {
            return "";
        }
        Address first = fromAddresses[0];
        if (first instanceof InternetAddress internetAddress) {
            return internetAddress.getAddress() == null ? "" : internetAddress.getAddress().trim();
        }
        String raw = first.toString();
        int start = raw.indexOf('<');
        int end = raw.indexOf('>');
        if (start >= 0 && end > start) {
            return raw.substring(start + 1, end).trim();
        }
        return raw.trim();
    }

    private String extractSenderName(Message message) throws MessagingException {
        Address[] fromAddresses = message.getFrom();
        if (fromAddresses == null || fromAddresses.length == 0) {
            return null;
        }
        Address first = fromAddresses[0];
        if (first instanceof InternetAddress internetAddress) {
            String personal = internetAddress.getPersonal();
            if (personal == null || personal.isBlank()) {
                return null;
            }
            return decodeMimeText(personal).trim();
        }
        return null;
    }

    private String firstHeader(Message message, String headerName) throws MessagingException {
        String[] headers = message.getHeader(headerName);
        if (headers == null || headers.length == 0 || headers[0] == null) {
            return null;
        }
        String trimmed = headers[0].trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private List<String> extractReplyReferenceIds(Message message) throws MessagingException {
        Set<String> ids = new LinkedHashSet<>();
        collectMessageIdTokens(message.getHeader("In-Reply-To"), ids);
        collectMessageIdTokens(message.getHeader("References"), ids);
        return new ArrayList<>(ids);
    }

    private void collectMessageIdTokens(String[] headerValues, Set<String> target) {
        if (headerValues == null) {
            return;
        }
        for (String header : headerValues) {
            if (header == null || header.isBlank()) {
                continue;
            }
            Matcher matcher = MESSAGE_ID_TOKEN_PATTERN.matcher(header);
            boolean matchedAny = false;
            while (matcher.find()) {
                target.add(matcher.group().trim());
                matchedAny = true;
            }
            if (!matchedAny) {
                for (String token : header.trim().split("\\s+")) {
                    if (!token.isBlank()) {
                        target.add(token.trim());
                    }
                }
            }
        }
    }

    private void extractContentRecursively(
            Part part,
            StringBuilder plainTextBody,
            StringBuilder htmlBody,
            List<IncomingAttachment> attachments) throws MessagingException, IOException {
        if (part.isMimeType("multipart/*")) {
            Object content = part.getContent();
            if (content instanceof Multipart multipart) {
                for (int i = 0; i < multipart.getCount(); i++) {
                    extractContentRecursively(multipart.getBodyPart(i), plainTextBody, htmlBody, attachments);
                }
            }
            return;
        }

        String disposition = part.getDisposition();
        String rawFileName = part.getFileName();
        boolean isAttachment = Part.ATTACHMENT.equalsIgnoreCase(disposition)
                || (rawFileName != null && !rawFileName.isBlank());

        if (isAttachment) {
            String originalName = decodeMimeText(rawFileName == null ? "attachment.bin" : rawFileName).trim();
            String extension = extractExtension(originalName);
            byte[] bytes;
            try (InputStream in = part.getInputStream()) {
                bytes = in.readAllBytes();
            }
            attachments.add(new IncomingAttachment(originalName, extension, part.getContentType(), bytes));
            return;
        }

        if (part.isMimeType("text/plain")) {
            Object content = part.getContent();
            if (content != null) {
                if (!plainTextBody.isEmpty()) {
                    plainTextBody.append("\n");
                }
                plainTextBody.append(content.toString());
            }
        } else if (part.isMimeType("text/html")) {
            Object content = part.getContent();
            if (content != null) {
                if (!htmlBody.isEmpty()) {
                    htmlBody.append("\n");
                }
                htmlBody.append(content.toString());
            }
        }
    }

    private String decodeMimeText(String text) {
        if (text == null) {
            return "";
        }
        try {
            return MimeUtility.decodeText(text);
        } catch (UnsupportedEncodingException ex) {
            return text;
        }
    }

    private String extractExtension(String fileName) {
        int dotIndex = fileName.lastIndexOf('.');
        if (dotIndex < 0 || dotIndex == fileName.length() - 1) {
            return "bin";
        }
        return fileName.substring(dotIndex + 1).trim().toLowerCase(Locale.ROOT);
    }

    private String stripHtml(String html) {
        if (html == null || html.isBlank()) {
            return "";
        }
        return html.replaceAll("(?is)<style.*?>.*?</style>", " ")
                .replaceAll("(?is)<script.*?>.*?</script>", " ")
                .replaceAll("(?i)<br\\s*/?>", "\n")
                .replaceAll("(?i)</p>", "\n")
                .replaceAll("<[^>]+>", " ")
                .replaceAll("[ \\t\\x0B\\f\\r]+", " ")
                .replaceAll("\\n\\s+", "\n")
                .trim();
    }

    String extractDecodedSubject(Message message) throws MessagingException {
        String[] headers = message.getHeader("Subject");
        String rawHeader = (headers != null && headers.length > 0) ? headers[0] : null;
        return decodeSubjectText(rawHeader, message.getSubject());
    }

    static String decodeSubjectText(String rawHeader, String mailSubjectFallback) {
        String source = rawHeader != null ? rawHeader : mailSubjectFallback;
        if (source == null) {
            return "";
        }
        String unfolded = MimeUtility.unfold(source);
        if (unfolded.contains("=?")) {
            try {
                return MimeUtility.decodeText(unfolded).trim();
            } catch (UnsupportedEncodingException ignored) {
                return unfolded.trim();
            }
        }
        return recoverRawUtf8IfApplicable(unfolded).trim();
    }

    private static String recoverRawUtf8IfApplicable(String value) {
        boolean hasLatin1HighByte = false;
        for (int i = 0; i < value.length(); i++) {
            char ch = value.charAt(i);
            if (ch > 0xFF) {
                return value;
            }
            if (ch >= 0x80) {
                hasLatin1HighByte = true;
            }
        }
        if (!hasLatin1HighByte) {
            return value;
        }
        try {
            byte[] rawBytes = value.getBytes(StandardCharsets.ISO_8859_1);
            return StandardCharsets.UTF_8.newDecoder()
                    .onMalformedInput(CodingErrorAction.REPORT)
                    .onUnmappableCharacter(CodingErrorAction.REPORT)
                    .decode(ByteBuffer.wrap(rawBytes))
                    .toString();
        } catch (CharacterCodingException ex) {
            return value;
        }
    }

    private Properties buildPop3Properties() {
        Properties props = new Properties();
        props.put("mail.store.protocol", "pop3");
        props.put("mail.pop3.host", credentials.getMailHost());
        props.put("mail.pop3.port", String.valueOf(credentials.getPortPop3()));
        props.put("mail.pop3.connectiontimeout", "10000");
        props.put("mail.pop3.timeout", "10000");
        return props;
    }

    private void closeQuietly(Folder inbox, Store store) {
        if (inbox != null && inbox.isOpen()) {
            try {
                inbox.close(true);
            } catch (MessagingException ex) {
                AppLogger.warning(LOG_SOURCE, "Error closing INBOX folder: " + ex.getMessage());
            }
        }
        if (store != null && store.isConnected()) {
            try {
                store.close();
            } catch (MessagingException ex) {
                AppLogger.warning(LOG_SOURCE, "Error closing POP3 store: " + ex.getMessage());
            }
        }
    }
}
