package com.tecnoweb.correo.core.email.gmail;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.tecnoweb.correo.core.logging.Logger;
import java.time.Instant;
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
    void porDefectoSoloProcesaLosCorreosQueLleganDespuesDeArrancar() {
        assertTrue(configuracion.soloNuevos());
        assertTrue(ConfiguracionGmail.desde(conSoloNuevos(" ")::get).soloNuevos());
        assertTrue(ConfiguracionGmail.desde(conSoloNuevos("TRUE")::get).soloNuevos());
    }

    @Test
    void conSoloNuevosEnFalseProcesaTodosLosNoLeidos() {
        ConfiguracionGmail todos = ConfiguracionGmail.desde(conSoloNuevos("False")::get);

        assertFalse(todos.soloNuevos());
        assertTrue(new ProveedorGmail(conSoloNuevos("false")::get, new Logger("GMAIL", List.of()))
                .politica().desde().isEmpty());
    }

    @Test
    void elProveedorTomaComoReferenciaElMomentoEnQueSeLevanta() {
        Instant antes = Instant.now();
        ProveedorGmail proveedor = new ProveedorGmail(conSoloNuevos("true")::get, new Logger("GMAIL", List.of()));
        Instant arranque = proveedor.politica().desde().orElseThrow();

        assertFalse(arranque.isBefore(antes));
        assertFalse(arranque.isAfter(Instant.now()));
    }

    @Test
    void unValorDeSoloNuevosInvalidoSeRechazaConUnMensajeClaro() {
        IllegalArgumentException error = assertThrows(IllegalArgumentException.class,
                () -> ConfiguracionGmail.desde(conSoloNuevos("talvez")::get));

        assertTrue(error.getMessage().contains("GMAIL_SOLO_NUEVOS"));
    }

    private Map<String, String> conSoloNuevos(String valor) {
        return Map.of("GMAIL_ADDRESS", "mesa@gmail.com", "GMAIL_APP_PASSWORD", "abcd", "GMAIL_SOLO_NUEVOS", valor);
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
