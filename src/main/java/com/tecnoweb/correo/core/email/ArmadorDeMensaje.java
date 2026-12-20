package com.tecnoweb.correo.core.email;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Date;
import java.util.Properties;
import javax.mail.Message;
import javax.mail.MessagingException;
import javax.mail.Session;
import javax.mail.internet.InternetAddress;
import javax.mail.internet.MimeMessage;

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
        MimeMessage mensaje = new MimeMessage(Session.getInstance(new Properties()));
        mensaje.setFrom(new InternetAddress(remitente));
        mensaje.setRecipient(Message.RecipientType.TO, new InternetAddress(destinatario, true));
        mensaje.setSubject(asunto, CODIFICACION);
        mensaje.setSentDate(new Date());
        mensaje.setContent(cuerpoHtml, "text/html; charset=" + CODIFICACION);
        if (enRespuestaA != null && !enRespuestaA.isBlank()) {
            mensaje.setHeader("In-Reply-To", enRespuestaA.trim());
            mensaje.setHeader("References", enRespuestaA.trim());
        }
        mensaje.saveChanges();
        return mensaje;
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
