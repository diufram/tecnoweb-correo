package com.tecnoweb.correo.shared.infra.email;

import com.tecnoweb.correo.shared.core.command.LexicalAnalyzer;
import com.tecnoweb.correo.shared.infra.logging.AppLogger;
import java.io.UnsupportedEncodingException;
import java.nio.ByteBuffer;
import java.nio.charset.CharacterCodingException;
import java.nio.charset.CodingErrorAction;
import java.nio.charset.StandardCharsets;
import java.util.Properties;
import java.util.concurrent.atomic.AtomicBoolean;
import javax.mail.Address;
import javax.mail.Flags;
import javax.mail.Folder;
import javax.mail.Message;
import javax.mail.MessagingException;
import javax.mail.Session;
import javax.mail.Store;
import javax.mail.internet.InternetAddress;
import javax.mail.internet.MimeUtility;

/**
 * Background POP3 polling listener that extracts the UTF-8 decoded Subject of incoming emails,
 * delegates command processing to {@link LexicalAnalyzer}, and deletes processed messages.
 */
public class Pop3MailListener implements Runnable {

    private static final String LOG_SOURCE = "POP3";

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
                    credentials.getMailPass()
            );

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
            AppLogger.error(LOG_SOURCE, "POP3 polling error: " + ex.getMessage());
        } finally {
            closeQuietly(inbox, store);
            polling.set(false);
        }
    }

    private void processSingleMessage(Message message) {
        try {
            String senderEmail = extractSenderEmail(message);
            String subject = extractDecodedSubject(message);

            AppLogger.info(LOG_SOURCE, "Received email from " + senderEmail + " | Subject: " + subject);
            lexicalAnalyzer.processMailSubject(senderEmail, subject);
        } catch (Exception ex) {
            AppLogger.error(LOG_SOURCE, "Failed to process message: " + ex.getMessage());
        } finally {
            markAsDeleted(message);
        }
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
