package com.tecnoweb.correo.shared.infra.email;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.charset.StandardCharsets;
import java.util.Properties;
import javax.activation.DataHandler;
import javax.mail.Message;
import javax.mail.Session;
import javax.mail.internet.InternetAddress;
import javax.mail.internet.MimeBodyPart;
import javax.mail.internet.MimeMessage;
import javax.mail.internet.MimeMultipart;
import javax.mail.util.ByteArrayDataSource;
import org.junit.jupiter.api.Test;

class Pop3MailListenerTest {

    @Test
    void extractsThreadHeadersSenderNameBodyAndAttachmentsFromMultipartMessage() throws Exception {
        Session session = Session.getInstance(new Properties());
        MimeMessage message = new MimeMessage(session);
        message.setFrom(new InternetAddress("externo@gmail.com", "Juan Perez", StandardCharsets.UTF_8.name()));
        message.setRecipient(Message.RecipientType.TO, new InternetAddress("grupo10sa@tecnoweb.org.bo"));
        message.setSubject("Re: [TCK-00001] No puedo ingresar a Moodle", StandardCharsets.UTF_8.name());
        message.setHeader("Message-ID", "<reply-001@mail.gmail.com>");
        message.setHeader("In-Reply-To", "<tck-00001-open@tecnoweb.org.bo>");
        message.setHeader("References", "<tck-00001-open@tecnoweb.org.bo> <prev@tecnoweb.org.bo>");

        MimeBodyPart textPart = new MimeBodyPart();
        textPart.setText("Adjunto la captura del error 403.", StandardCharsets.UTF_8.name());

        byte[] pngBytes = new byte[] { 1, 2, 3, 4, 5 };
        MimeBodyPart attachmentPart = new MimeBodyPart();
        attachmentPart.setDataHandler(new DataHandler(new ByteArrayDataSource(pngBytes, "image/png")));
        attachmentPart.setFileName("captura_error.PNG");
        attachmentPart.setDisposition(MimeBodyPart.ATTACHMENT);

        MimeMultipart multipart = new MimeMultipart("mixed");
        multipart.addBodyPart(textPart);
        multipart.addBodyPart(attachmentPart);
        message.setContent(multipart);
        message.saveChanges();
        message.setHeader("Message-ID", "<reply-001@mail.gmail.com>");

        Pop3MailListener listener = new Pop3MailListener(null, null);
        IncomingMailMessage extracted = listener.extractIncomingMail(message);

        assertEquals("externo@gmail.com", extracted.senderEmail());
        assertEquals("Juan Perez", extracted.senderName());
        assertEquals("Re: [TCK-00001] No puedo ingresar a Moodle", extracted.subject());
        assertEquals("<reply-001@mail.gmail.com>", extracted.messageId());
        assertEquals(2, extracted.replyReferenceIds().size());
        assertTrue(extracted.replyReferenceIds().contains("<tck-00001-open@tecnoweb.org.bo>"));
        assertTrue(extracted.replyReferenceIds().contains("<prev@tecnoweb.org.bo>"));
        assertEquals("Adjunto la captura del error 403.", extracted.bodyText());

        assertEquals(1, extracted.attachments().size());
        IncomingAttachment attachment = extracted.attachments().get(0);
        assertEquals("captura_error.PNG", attachment.originalName());
        assertEquals("png", attachment.extension());
        assertArrayEquals(pngBytes, attachment.content());
    }
}
