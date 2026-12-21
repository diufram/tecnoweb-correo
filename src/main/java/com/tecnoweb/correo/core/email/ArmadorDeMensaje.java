package com.tecnoweb.correo.core.email;

import com.tecnoweb.correo.core.adjuntos.ArchivoAdjunto;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.Properties;
import javax.activation.DataHandler;
import javax.activation.FileDataSource;
import javax.mail.Message;
import javax.mail.MessagingException;
import javax.mail.Session;
import javax.mail.internet.InternetAddress;
import javax.mail.internet.MimeBodyPart;
import javax.mail.internet.MimeMessage;
import javax.mail.internet.MimeMultipart;
import javax.mail.internet.MimeUtility;

/**
 * Arma el mensaje de salida igual para todos los proveedores: asunto codificado en UTF-8 (RFC 2047),
 * cuerpo HTML, fecha y Message-ID. Cada enviador solo decide cómo transmitirlo.
 */
public class ArmadorDeMensaje {
    private static final String CODIFICACION = "UTF-8";

    public MimeMessage armar(String remitente, String destinatario, String asunto, String cuerpoHtml)
            throws MessagingException {
        return armar(remitente, destinatario, asunto, cuerpoHtml, null);
    }

    public MimeMessage armar(String remitente, String destinatario, String asunto, String cuerpoHtml,
            String enRespuestaA) throws MessagingException {
        return armar(remitente, new CorreoSaliente(destinatario, asunto, cuerpoHtml, enRespuestaA));
    }

    public MimeMessage armar(String remitente, CorreoSaliente correo) throws MessagingException {
        MimeMessage mensaje = new MensajeConIdFijo(Session.getInstance(new Properties()));
        mensaje.setFrom(new InternetAddress(remitente));
        mensaje.setRecipient(Message.RecipientType.TO, new InternetAddress(correo.destinatario(), true));
        mensaje.setSubject(correo.asunto(), CODIFICACION);
        mensaje.setSentDate(new Date());
        poner(mensaje, correo);
        if (correo.enRespuestaA() != null && !correo.enRespuestaA().isBlank()) {
            mensaje.setHeader("In-Reply-To", correo.enRespuestaA().trim());
            mensaje.setHeader("References", correo.enRespuestaA().trim());
        }
        if (correo.idMensaje() != null && !correo.idMensaje().isBlank()) {
            mensaje.setHeader("Message-ID", correo.idMensaje().trim());
        }
        mensaje.saveChanges();
        return mensaje;
    }

    /** Solo HTML, o HTML más un adjunto por cada archivo (multiparte). */
    private void poner(MimeMessage mensaje, CorreoSaliente correo) throws MessagingException {
        String tipoHtml = "text/html; charset=" + CODIFICACION;
        if (correo.archivos().isEmpty()) {
            mensaje.setContent(correo.cuerpoHtml(), tipoHtml);
            return;
        }
        MimeMultipart partes = new MimeMultipart("mixed");
        MimeBodyPart html = new MimeBodyPart();
        html.setContent(correo.cuerpoHtml(), tipoHtml);
        partes.addBodyPart(html);
        for (ArchivoAdjunto archivo : correo.archivos()) {
            MimeBodyPart adjunto = new MimeBodyPart();
            adjunto.setDataHandler(new DataHandler(new FileDataSource(archivo.ruta().toFile())));
            try {
                adjunto.setFileName(MimeUtility.encodeText(archivo.nombre(), CODIFICACION, "B"));
            } catch (java.io.UnsupportedEncodingException ex) {
                adjunto.setFileName(archivo.nombre());
            }
            partes.addBodyPart(adjunto);
        }
        mensaje.setContent(partes);
    }

    /** Un MimeMessage que respeta el Message-ID que se le puso en lugar de generar siempre uno nuevo. */
    private static final class MensajeConIdFijo extends MimeMessage {
        MensajeConIdFijo(Session sesion) {
            super(sesion);
        }

        @Override
        protected void updateMessageID() throws MessagingException {
            if (getHeader("Message-ID") == null) {
                super.updateMessageID();
            }
        }
    }

    /** Texto listo para la fase DATA de SMTP: CRLF, dot-stuffing y el punto final. */
    public String comoDatosSmtp(MimeMessage mensaje) throws MessagingException, IOException {
        ByteArrayOutputStream salida = new ByteArrayOutputStream();
        mensaje.writeTo(salida);
        String texto = salida.toString(StandardCharsets.US_ASCII).replaceAll("\r?\n", "\r\n");
        if (!texto.endsWith("\r\n")) {
            texto += "\r\n";
        }
        String conPuntosEscapados = texto.replaceAll("(?m)^\\.", "..");
        return conPuntosEscapados + ".\r\n";
    }
}
