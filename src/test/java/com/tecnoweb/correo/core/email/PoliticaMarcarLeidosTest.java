package com.tecnoweb.correo.core.email;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.tecnoweb.correo.core.comandos.Comando;
import com.tecnoweb.correo.core.logging.Logger;
import java.util.ArrayList;
import java.util.List;
import javax.mail.FetchProfile;
import javax.mail.Flags;
import javax.mail.Folder;
import javax.mail.Message;
import javax.mail.Store;
import javax.mail.search.SearchTerm;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class PoliticaMarcarLeidosTest {
    private final ExtractorCorreo extractor = mock(ExtractorCorreo.class);
    private final Store almacen = mock(Store.class);
    private final Folder bandeja = mock(Folder.class);
    private final Message comando = mock(Message.class);
    private final Message correoNormal = mock(Message.class);
    private final List<CorreoRecibido> recibidos = new ArrayList<>();
    private final LectorJavaMail lector = new LectorJavaMail(() -> almacen, extractor,
            new Logger("CORREO", List.of()),
            new PoliticaMarcarLeidos(Comando::tieneFormato, extractor));

    @BeforeEach
    void prepararBuzon() throws Exception {
        when(almacen.getFolder("INBOX")).thenReturn(bandeja);
        when(almacen.isConnected()).thenReturn(true);
        when(bandeja.isOpen()).thenReturn(true);
        when(bandeja.search(any(SearchTerm.class))).thenReturn(new Message[] {correoNormal, comando});
        when(extractor.extraerAsunto(comando)).thenReturn("AYUDA[*]");
        when(extractor.extraerAsunto(correoNormal)).thenReturn("Oferta de la semana");
        when(extractor.extraer(comando)).thenReturn(new CorreoRecibido("<id@x>", "ana@correo.com", "AYUDA[*]", ""));
    }

    @Test
    void entregaSoloLosNoLeidosConFormatoDeComandoYLosMarcaComoLeidos() throws Exception {
        lector.leerPendientes(recibidos::add);

        assertEquals(1, recibidos.size());
        assertEquals("AYUDA[*]", recibidos.get(0).asunto());
        verify(comando).setFlag(Flags.Flag.SEEN, true);
        verify(comando, never()).setFlag(Flags.Flag.DELETED, true);
    }

    @Test
    void losCorreosQueNoSonComandosNoSeLeenNiSeTocan() throws Exception {
        lector.leerPendientes(recibidos::add);

        verify(extractor, never()).extraer(correoNormal);
        verify(correoNormal, never()).setFlag(any(Flags.Flag.class), anyBoolean());
    }

    @Test
    void cierraLaBandejaSinEliminarNada() throws Exception {
        lector.leerPendientes(recibidos::add);

        verify(bandeja).close(false);
    }

    @Test
    void siElConsumidorFallaElCorreoSigueSinLeer() throws Exception {
        lector.leerPendientes(correo -> {
            throw new IllegalStateException("sin espacio");
        });

        verify(comando, never()).setFlag(any(Flags.Flag.class), anyBoolean());
    }

    @Test
    void traeLosAsuntosDeTodosLosNoLeidosEnUnSoloLote() throws Exception {
        lector.leerPendientes(recibidos::add);

        verify(bandeja).fetch(any(Message[].class), any(FetchProfile.class));
    }

    @Test
    void cuentaSoloLosComandosNoLeidos() {
        assertEquals(1, lector.contarPendientes());
    }
}
