package com.tecnoweb.correo.core.email;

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

import com.tecnoweb.correo.core.comandos.AnalizadorLexico;
import com.tecnoweb.correo.core.dto.RespuestaDTO;
import com.tecnoweb.correo.core.logging.Bitacora;

/**
 * Background POP3 polling listener that extracts the UTF-8 decoded Subject of
 * incoming emails,
 * delegates command processing to {@link AnalizadorLexico}, and deletes
 * processed messages.
 */
public class Pop3MailListener implements Runnable {

    private static final String LOG_SOURCE = "POP3";
    private static final Pattern MESSAGE_ID_TOKEN_PATTERN = Pattern.compile("<[^>\\s]+>");

    private final CredencialesCorreo credentials;
    private final AnalizadorLexico analizador;
    private final SmtpServicio smtpServicio;
    private final AtomicBoolean polling = new AtomicBoolean(false);

    public Pop3MailListener(AnalizadorLexico analizador, SmtpServicio smtpServicio) {
        this(new CredencialesCorreo(), analizador, smtpServicio);
    }

    public Pop3MailListener(CredencialesCorreo credentials, AnalizadorLexico analizador, SmtpServicio smtpServicio) {
        this.credentials = credentials;
        this.analizador = analizador;
        this.smtpServicio = smtpServicio;
    }

    @Override
    public void run() {
        if (!polling.compareAndSet(false, true)) {
            return;
        }

        Store store = null;
        Folder inbox = null;
        try {
            Session session = Session.getInstance(armarPropiedadesPop3());
            store = session.getStore("pop3");
            store.connect(
                    credentials.getServidor(),
                    credentials.getPuertoPop3(),
                    credentials.getUsuario(),
                    credentials.getContrasenia());

            inbox = store.getFolder("INBOX");
            inbox.open(Folder.READ_WRITE);

            Message[] messages = inbox.getMessages();
            if (messages.length == 0) {
                return;
            }

            Bitacora.informar(LOG_SOURCE, "Processing " + messages.length + " incoming message(s)");
            for (Message message : messages) {
                procesarMensaje(message);
            }
        } catch (Exception ex) {
            Bitacora.error(LOG_SOURCE, "POP3 polling error: " + ex.getMessage(), ex);
        } finally {
            cerrarSilenciosamente(inbox, store);
            polling.set(false);
        }
    }

    private void procesarMensaje(Message message) {
        try {
            CorreoEntrante incomingMail = extraerCorreoEntrante(message);

            Bitacora.informar(LOG_SOURCE, "processSingleMessage: correo recibido de " + incomingMail.remitente()
                    + " con asunto '" + incomingMail.asunto() + "' y "
                    + incomingMail.adjuntos().size() + " adjunto(s)");
            responderCorreo(incomingMail);
        } catch (Exception ex) {
            Bitacora.error(LOG_SOURCE, "processSingleMessage: no se pudo procesar el correo. Detalle: "
                    + ex.getMessage(), ex);
        } finally {
            marcarComoBorrado(message);
        }
    }

    /** Pasa el correo al analizador y envía por SMTP la respuesta que este devuelve. */
    private void responderCorreo(CorreoEntrante incomingMail) {
        if (incomingMail.remitente() == null || incomingMail.remitente().isBlank()) {
            Bitacora.advertir(LOG_SOURCE, "responderCorreo: el correo con asunto '" + incomingMail.asunto()
                    + "' no tiene remitente, no se puede responder");
            return;
        }
        RespuestaDTO respuesta = analizador.analizar(incomingMail);
        smtpServicio.enviarRespuesta(incomingMail.remitente(), respuesta);
    }

    CorreoEntrante extraerCorreoEntrante(Message message) throws MessagingException, IOException {
        String remitente = extraerCorreoRemitente(message);
        String nombreRemitente = extraerNombreRemitente(message);
        String asunto = extraerAsuntoDecodificado(message);
        String idMensaje = primerEncabezado(message, "Message-ID");
        List<String> idsReferencia = extraerIdsReferencia(message);

        StringBuilder plainTextBody = new StringBuilder();
        StringBuilder htmlBody = new StringBuilder();
        List<AdjuntoEntrante> adjuntos = new ArrayList<>();
        extraerContenidoRecursivamente(message, plainTextBody, htmlBody, adjuntos);

        String textoCuerpo = !plainTextBody.isEmpty()
                ? plainTextBody.toString().trim()
                : quitarHtml(htmlBody.toString()).trim();

        return new CorreoEntrante(
                remitente,
                nombreRemitente,
                asunto,
                idMensaje,
                idsReferencia,
                textoCuerpo,
                adjuntos);
    }

    private void marcarComoBorrado(Message message) {
        try {
            message.setFlag(Flags.Flag.DELETED, true);
        } catch (MessagingException ex) {
            Bitacora.advertir(LOG_SOURCE, "markAsDeleted: no se pudo marcar el correo como borrado en el servidor POP3. Detalle: "
                    + ex.getMessage());
        }
    }

    private String extraerCorreoRemitente(Message message) throws MessagingException {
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

    private String extraerNombreRemitente(Message message) throws MessagingException {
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
            return decodificarTextoMime(personal).trim();
        }
        return null;
    }

    private String primerEncabezado(Message message, String headerName) throws MessagingException {
        String[] headers = message.getHeader(headerName);
        if (headers == null || headers.length == 0 || headers[0] == null) {
            return null;
        }
        String trimmed = headers[0].trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private List<String> extraerIdsReferencia(Message message) throws MessagingException {
        Set<String> ids = new LinkedHashSet<>();
        recolectarIdsMensaje(message.getHeader("In-Reply-To"), ids);
        recolectarIdsMensaje(message.getHeader("References"), ids);
        return new ArrayList<>(ids);
    }

    private void recolectarIdsMensaje(String[] headerValues, Set<String> target) {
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

    private void extraerContenidoRecursivamente(
            Part part,
            StringBuilder plainTextBody,
            StringBuilder htmlBody,
            List<AdjuntoEntrante> adjuntos) throws MessagingException, IOException {
        if (part.isMimeType("multipart/*")) {
            Object contenido = part.getContent();
            if (contenido instanceof Multipart multipart) {
                for (int i = 0; i < multipart.getCount(); i++) {
                    extraerContenidoRecursivamente(multipart.getBodyPart(i), plainTextBody, htmlBody, adjuntos);
                }
            }
            return;
        }

        String disposition = part.getDisposition();
        String rawFileName = part.getFileName();
        boolean isAttachment = Part.ATTACHMENT.equalsIgnoreCase(disposition)
                || (rawFileName != null && !rawFileName.isBlank());

        if (isAttachment) {
            String nombreOriginal = decodificarTextoMime(rawFileName == null ? "attachment.bin" : rawFileName).trim();
            String extension = extraerExtension(nombreOriginal);
            byte[] bytes;
            try (InputStream in = part.getInputStream()) {
                bytes = in.readAllBytes();
            }
            adjuntos.add(new AdjuntoEntrante(nombreOriginal, extension, part.getContentType(), bytes));
            return;
        }

        if (part.isMimeType("text/plain")) {
            Object contenido = part.getContent();
            if (contenido != null) {
                if (!plainTextBody.isEmpty()) {
                    plainTextBody.append("\n");
                }
                plainTextBody.append(contenido.toString());
            }
        } else if (part.isMimeType("text/html")) {
            Object contenido = part.getContent();
            if (contenido != null) {
                if (!htmlBody.isEmpty()) {
                    htmlBody.append("\n");
                }
                htmlBody.append(contenido.toString());
            }
        }
    }

    private String decodificarTextoMime(String text) {
        if (text == null) {
            return "";
        }
        try {
            return MimeUtility.decodeText(text);
        } catch (UnsupportedEncodingException ex) {
            return text;
        }
    }

    private String extraerExtension(String fileName) {
        int dotIndex = fileName.lastIndexOf('.');
        if (dotIndex < 0 || dotIndex == fileName.length() - 1) {
            return "bin";
        }
        return fileName.substring(dotIndex + 1).trim().toLowerCase(Locale.ROOT);
    }

    private String quitarHtml(String html) {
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

    String extraerAsuntoDecodificado(Message message) throws MessagingException {
        String[] headers = message.getHeader("Subject");
        String rawHeader = (headers != null && headers.length > 0) ? headers[0] : null;
        return decodificarAsunto(rawHeader, message.getSubject());
    }

    static String decodificarAsunto(String rawHeader, String mailSubjectFallback) {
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
        return recuperarUtf8Crudo(unfolded).trim();
    }

    private static String recuperarUtf8Crudo(String value) {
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

    private Properties armarPropiedadesPop3() {
        Properties props = new Properties();
        props.put("mail.store.protocol", "pop3");
        props.put("mail.pop3.host", credentials.getServidor());
        props.put("mail.pop3.port", String.valueOf(credentials.getPuertoPop3()));
        props.put("mail.pop3.connectiontimeout", "10000");
        props.put("mail.pop3.timeout", "10000");
        return props;
    }

    private void cerrarSilenciosamente(Folder inbox, Store store) {
        if (inbox != null && inbox.isOpen()) {
            try {
                inbox.close(true);
            } catch (MessagingException ex) {
                Bitacora.advertir(LOG_SOURCE, "Error closing INBOX folder: " + ex.getMessage());
            }
        }
        if (store != null && store.isConnected()) {
            try {
                store.close();
            } catch (MessagingException ex) {
                Bitacora.advertir(LOG_SOURCE, "Error closing POP3 store: " + ex.getMessage());
            }
        }
    }
}
