package com.tecnoweb.correo.core.email;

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

class ExtractorCorreoTest {
    private final ExtractorCorreo extractor = new ExtractorCorreo();

    @Test
    void extraeRemitenteAsuntoIdYCuerpoIgnorandoAdjuntos() throws Exception {
        MimeMessage mensaje = mensajeBase("REGISTRAR_X[\"Ana\"]");
        mensaje.setHeader("Message-ID", "<id-001@mail.gmail.com>");

        MimeBodyPart cuerpo = new MimeBodyPart();
        cuerpo.setText("Texto del cuerpo.", StandardCharsets.UTF_8.name());
        MimeBodyPart adjunto = new MimeBodyPart();
        adjunto.setDataHandler(new DataHandler(new ByteArrayDataSource(new byte[] {1, 2, 3}, "image/png")));
        adjunto.setFileName("captura.png");
        adjunto.setDisposition(MimeBodyPart.ATTACHMENT);
        MimeMultipart multiparte = new MimeMultipart("mixed");
        multiparte.addBodyPart(cuerpo);
        multiparte.addBodyPart(adjunto);
        mensaje.setContent(multiparte);
        mensaje.saveChanges();
        mensaje.setHeader("Message-ID", "<id-001@mail.gmail.com>");

        CorreoRecibido correo = extractor.extraer(mensaje);

        assertEquals("externo@gmail.com", correo.remitente());
        assertEquals("REGISTRAR_X[\"Ana\"]", correo.asunto());
        assertEquals("<id-001@mail.gmail.com>", correo.idMensaje());
        assertEquals("Texto del cuerpo.", correo.cuerpo());
    }

    @Test
    void guardaLasCabecerasQueSirvenParaFiltrarYParaLosHilos() throws Exception {
        MimeMessage mensaje = mensajeBase("Re: [TCK-0000105] No puedo subir");
        mensaje.setText("x");
        mensaje.saveChanges();
        mensaje.setHeader("Auto-Submitted", "auto-replied");
        mensaje.setHeader("In-Reply-To", "<hilo-1@mesa>");

        CorreoRecibido correo = extractor.extraer(mensaje);

        assertEquals("auto-replied", correo.cabecera("auto-submitted").orElseThrow());
        assertEquals("<hilo-1@mesa>", correo.cabecera("In-Reply-To").orElseThrow());
        assertTrue(correo.cabecera("Precedence").isEmpty());
    }

    @Test
    void usaElHtmlSinEtiquetasCuandoNoHayTextoPlano() throws Exception {
        MimeMessage mensaje = mensajeBase("AYUDA[*]");
        mensaje.setContent("<p>Hola <b>mundo</b></p>", "text/html; charset=UTF-8");
        mensaje.saveChanges();

        assertEquals("Hola mundo", extractor.extraer(mensaje).cuerpo());
    }

    @Test
    void generaUnIdPropioCuandoElCorreoNoTraeMessageId() throws Exception {
        MimeMessage mensaje = mensajeBase("AYUDA[*]");
        mensaje.setText("x");
        mensaje.saveChanges();
        mensaje.removeHeader("Message-ID");

        assertTrue(extractor.extraer(mensaje).idMensaje().startsWith("sin-id-"));
    }

    @Test
    void decodificaUnAsuntoCodificadoEnMime() {
        assertEquals("Acción", ExtractorCorreo.decodificarAsunto("=?UTF-8?Q?Acci=C3=B3n?=", null));
    }

    private MimeMessage mensajeBase(String asunto) throws Exception {
        MimeMessage mensaje = new MimeMessage(Session.getInstance(new Properties()));
        mensaje.setFrom(new InternetAddress("externo@gmail.com", "Juan Perez", StandardCharsets.UTF_8.name()));
        mensaje.setRecipient(Message.RecipientType.TO, new InternetAddress("grupo10sa@tecnoweb.org.bo"));
        mensaje.setSubject(asunto, StandardCharsets.UTF_8.name());
        return mensaje;
    }
}
