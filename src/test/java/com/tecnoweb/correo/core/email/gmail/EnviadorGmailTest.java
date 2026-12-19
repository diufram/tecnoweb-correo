package com.tecnoweb.correo.core.email.gmail;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.tecnoweb.correo.core.logging.Logger;
import java.util.List;
import java.util.Map;
import javax.mail.Message;
import javax.mail.internet.MimeMessage;
import org.junit.jupiter.api.Test;

class EnviadorGmailTest {
    private final ConfiguracionGmail configuracion = ConfiguracionGmail.desde(Map.of(
            "GMAIL_ADDRESS", "mesa@gmail.com",
            "GMAIL_APP_PASSWORD", "abcd efgh ijkl mnop")::get);
    private final EnviadorGmail enviador = new EnviadorGmail(configuracion, new Logger("GMAIL", List.of()));

    @Test
    void armaElMensajeConRemitenteDestinatarioAsuntoYHtml() throws Exception {
        MimeMessage mensaje = enviador.armarMensaje("ana@correo.com", "Respuesta del sistema", "<p>Hola ñandú</p>");

        assertEquals("mesa@gmail.com", mensaje.getFrom()[0].toString());
        assertEquals("ana@correo.com", mensaje.getRecipients(Message.RecipientType.TO)[0].toString());
        assertEquals("Respuesta del sistema", mensaje.getSubject());
        assertTrue(mensaje.getContentType().startsWith("text/html"));
        assertEquals("<p>Hola ñandú</p>", mensaje.getContent());
    }

    @Test
    void laContraseniaDeAplicacionSeGuardaSinEspacios() {
        assertEquals("abcdefghijklmnop", configuracion.contrasenia());
    }

    @Test
    void usaLosServidoresDeGoogle() {
        assertEquals("imap.gmail.com", configuracion.servidorImap());
        assertEquals(993, configuracion.puertoImap());
        assertEquals("smtp.gmail.com", configuracion.servidorSmtp());
        assertEquals(587, configuracion.puertoSmtp());
    }

    @Test
    void exigeLaDireccionYLaContraseniaDeAplicacion() {
        IllegalArgumentException sinDireccion = assertThrows(IllegalArgumentException.class,
                () -> ConfiguracionGmail.desde(Map.of("GMAIL_APP_PASSWORD", "clave")::get));
        IllegalArgumentException sinContrasenia = assertThrows(IllegalArgumentException.class,
                () -> ConfiguracionGmail.desde(Map.of("GMAIL_ADDRESS", "mesa@gmail.com", "GMAIL_APP_PASSWORD", " ")::get));

        assertTrue(sinDireccion.getMessage().contains("GMAIL_ADDRESS"));
        assertTrue(sinContrasenia.getMessage().contains("GMAIL_APP_PASSWORD"));
    }
}
