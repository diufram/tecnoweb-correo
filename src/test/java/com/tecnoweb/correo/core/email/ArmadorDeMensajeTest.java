package com.tecnoweb.correo.core.email;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import javax.mail.Message;
import javax.mail.internet.AddressException;
import javax.mail.internet.MimeMessage;
import org.junit.jupiter.api.Test;

class ArmadorDeMensajeTest {
    private final ArmadorDeMensaje armador = new ArmadorDeMensaje();

    @Test
    void armaElMensajeConTodasLasCabecerasNecesarias() throws Exception {
        MimeMessage mensaje = armador.armar("mesa@gmail.com", "ana@correo.com", "Mesa de ayuda - Técnico Registrado",
                "<p>Hola ñandú</p>");

        assertEquals("mesa@gmail.com", mensaje.getFrom()[0].toString());
        assertEquals("ana@correo.com", mensaje.getRecipients(Message.RecipientType.TO)[0].toString());
        assertEquals("Mesa de ayuda - Técnico Registrado", mensaje.getSubject());
        assertTrue(mensaje.getHeader("Subject")[0].startsWith("=?UTF-8?"));
        assertTrue(mensaje.getContentType().startsWith("text/html"));
        assertEquals("<p>Hola ñandú</p>", mensaje.getContent());
        assertNotNull(mensaje.getSentDate());
        assertNotNull(mensaje.getMessageID());
    }

    @Test
    void losDatosSmtpSonAsciiTerminanEnPuntoYEscapanLosPuntosIniciales() throws Exception {
        String datos = armador.comoDatosSmtp(armador.armar("mesa@x.com", "ana@correo.com", "Ñandú", ".\n.linea"));

        assertTrue(datos.chars().allMatch(caracter -> caracter < 128));
        assertTrue(datos.endsWith("\r\n.\r\n"));
        String sinFinal = datos.substring(0, datos.length() - 3);
        assertTrue(sinFinal.lines().noneMatch(linea -> linea.equals(".")));
        assertTrue(sinFinal.lines().filter(linea -> linea.startsWith(".")).allMatch(linea -> linea.startsWith("..")));
    }

    @Test
    void rechazaUnDestinatarioMalFormado() {
        assertThrows(AddressException.class, () -> armador.armar("mesa@x.com", "no es un correo", "x", "y"));
    }
}
