package com.tecnoweb.correo.core.email;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.tecnoweb.correo.core.logging.Logger;
import java.util.ArrayList;
import java.util.List;
import javax.mail.Flags;
import javax.mail.Folder;
import javax.mail.Message;
import javax.mail.MessagingException;
import javax.mail.Store;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class LectorJavaMailTest {
    private final Logger logger = new Logger("CORREO", List.of());
    private final ExtractorCorreo extractor = mock(ExtractorCorreo.class);
    private final Store almacen = mock(Store.class);
    private final Folder bandeja = mock(Folder.class);
    private final Message mensaje = mock(Message.class);
    private final List<CorreoRecibido> recibidos = new ArrayList<>();
    private final LectorJavaMail lector = new LectorJavaMail(() -> almacen, extractor, logger);

    @BeforeEach
    void prepararBuzon() throws Exception {
        when(almacen.getFolder("INBOX")).thenReturn(bandeja);
        when(almacen.isConnected()).thenReturn(true);
        when(bandeja.isOpen()).thenReturn(true);
        when(bandeja.getMessages()).thenReturn(new Message[] {mensaje});
    }

    @Test
    void entregaElCorreoYLoBorraDelServidor() throws Exception {
        when(extractor.extraer(mensaje)).thenReturn(correo("ana@correo.com"));

        lector.leerPendientes(recibidos::add);

        assertEquals(1, recibidos.size());
        verify(mensaje).setFlag(Flags.Flag.DELETED, true);
        verify(bandeja).close(true);
        verify(almacen).close();
    }

    @Test
    void siElConsumidorFallaElCorreoSeConservaEnElServidor() throws Exception {
        when(extractor.extraer(mensaje)).thenReturn(correo("ana@correo.com"));

        lector.leerPendientes(correo -> {
            throw new IllegalStateException("sin espacio");
        });

        verify(mensaje, never()).setFlag(any(Flags.Flag.class), org.mockito.ArgumentMatchers.anyBoolean());
    }

    @Test
    void descartaYBorraUnCorreoSinRemitente() throws Exception {
        when(extractor.extraer(mensaje)).thenReturn(correo(""));

        lector.leerPendientes(recibidos::add);

        assertEquals(0, recibidos.size());
        verify(mensaje).setFlag(Flags.Flag.DELETED, true);
    }

    @Test
    void descartaYBorraUnCorreoQueNoSePuedeLeer() throws Exception {
        when(extractor.extraer(mensaje)).thenThrow(new MessagingException("MIME roto"));

        lector.leerPendientes(recibidos::add);

        assertEquals(0, recibidos.size());
        verify(mensaje).setFlag(Flags.Flag.DELETED, true);
    }

    @Test
    void ignoraLosCorreosYaMarcadosComoBorrados() throws Exception {
        when(mensaje.isSet(Flags.Flag.DELETED)).thenReturn(true);

        lector.leerPendientes(recibidos::add);

        assertEquals(0, recibidos.size());
        verify(extractor, never()).extraer(any());
    }

    @Test
    void siNoSePuedeAbrirElBuzonNoLanzaYNoEntregaNada() {
        LectorJavaMail sinBuzon = new LectorJavaMail(() -> {
            throw new MessagingException("sin conexión");
        }, extractor, logger);

        sinBuzon.leerPendientes(recibidos::add);

        assertEquals(0, recibidos.size());
    }

    @Test
    void cuentaLosCorreosPendientesSinConsumirlos() throws Exception {
        when(bandeja.getMessageCount()).thenReturn(7);

        assertEquals(7, lector.contarPendientes());
        verify(bandeja).open(Folder.READ_ONLY);
        verify(mensaje, never()).setFlag(any(Flags.Flag.class), org.mockito.ArgumentMatchers.anyBoolean());
    }

    @Test
    void contarPendientesInformaConUnMensajeClaroSiNoSePuedeAbrirElBuzon() {
        LectorJavaMail sinBuzon = new LectorJavaMail(() -> {
            throw new MessagingException("credenciales inválidas");
        }, extractor, logger);

        IllegalStateException error = org.junit.jupiter.api.Assertions.assertThrows(IllegalStateException.class,
                sinBuzon::contarPendientes);

        assertTrue(error.getMessage().contains("credenciales inválidas"));
    }

    private CorreoRecibido correo(String remitente) {
        return new CorreoRecibido("<id@x>", remitente, "AYUDA[*]", "");
    }
}
