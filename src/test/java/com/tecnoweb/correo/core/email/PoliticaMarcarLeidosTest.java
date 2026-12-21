package com.tecnoweb.correo.core.email;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertInstanceOf;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.tecnoweb.correo.core.logging.Logger;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Date;
import java.util.List;
import javax.mail.Flags;
import javax.mail.Folder;
import javax.mail.Message;
import javax.mail.Store;
import javax.mail.search.AndTerm;
import javax.mail.search.FlagTerm;
import javax.mail.search.ReceivedDateTerm;
import javax.mail.search.SearchTerm;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Nested;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class PoliticaMarcarLeidosTest {
    private static final Instant ARRANQUE = Instant.parse("2026-12-20T15:00:00Z");

    private final ExtractorCorreo extractor = mock(ExtractorCorreo.class);
    private final Store almacen = mock(Store.class);
    private final Folder bandeja = mock(Folder.class);
    private final Message comando = mock(Message.class);
    private final Message correoNormal = mock(Message.class);
    private final List<CorreoRecibido> recibidos = new ArrayList<>();

    @BeforeEach
    void prepararBuzon() throws Exception {
        when(almacen.getFolder("INBOX")).thenReturn(bandeja);
        when(almacen.isConnected()).thenReturn(true);
        when(bandeja.isOpen()).thenReturn(true);
        when(extractor.extraer(comando)).thenReturn(new CorreoRecibido("<id@x>", "ana@correo.com", "HELP[]", ""));
        when(extractor.extraer(correoNormal))
                .thenReturn(new CorreoRecibido("<id@y>", "ana@correo.com", "hola, necesito ayuda", ""));
    }

    private LectorJavaMail lectorCon(PoliticaMarcarLeidos politica, Message... noLeidos) throws Exception {
        when(bandeja.search(any(SearchTerm.class))).thenReturn(noLeidos);
        return new LectorJavaMail(() -> almacen, extractor, new Logger("CORREO", List.of()), politica);
    }

    @Nested
    class SinFiltroDeArranque {
        @Test
        void entregaTodosLosNoLeidosSinDecidirQueEsComandoYLosMarcaComoLeidos() throws Exception {
            lectorCon(new PoliticaMarcarLeidos(), correoNormal, comando).leerPendientes(recibidos::add);

            assertEquals(2, recibidos.size());
            verify(comando).setFlag(Flags.Flag.SEEN, true);
            verify(correoNormal).setFlag(Flags.Flag.SEEN, true);
            verify(comando, never()).setFlag(Flags.Flag.DELETED, true);
        }

        @Test
        void buscaSoloPorNoLeidos() throws Exception {
            lectorCon(new PoliticaMarcarLeidos(), comando).leerPendientes(recibidos::add);

            assertInstanceOf(FlagTerm.class, terminoBuscado());
        }

        @Test
        void cierraLaBandejaSinEliminarNada() throws Exception {
            lectorCon(new PoliticaMarcarLeidos(), comando).leerPendientes(recibidos::add);

            verify(bandeja).close(false);
        }

        @Test
        void siElConsumidorFallaElCorreoSigueSinLeer() throws Exception {
            lectorCon(new PoliticaMarcarLeidos(), comando, correoNormal).leerPendientes(correo -> {
                throw new IllegalStateException("sin espacio");
            });

            verify(comando, never()).setFlag(any(Flags.Flag.class), anyBoolean());
            verify(correoNormal, never()).setFlag(any(Flags.Flag.class), anyBoolean());
        }

        @Test
        void cuentaTodosLosNoLeidos() throws Exception {
            assertEquals(2, lectorCon(new PoliticaMarcarLeidos(), comando, correoNormal).contarPendientes());
        }
    }

    @Nested
    class SoloLosRecibidosDespuesDelArranque {
        private final PoliticaMarcarLeidos politica = new PoliticaMarcarLeidos(ARRANQUE);

        @Test
        void unNoLeidoAnteriorAlArranqueNoSeLeeNiSeMarca() throws Exception {
            recibidoEn(correoNormal, ARRANQUE.minusSeconds(60));
            recibidoEn(comando, ARRANQUE.plusSeconds(30));

            lectorCon(politica, correoNormal, comando).leerPendientes(recibidos::add);

            assertEquals(1, recibidos.size());
            assertEquals("HELP[]", recibidos.get(0).asunto());
            verify(comando).setFlag(Flags.Flag.SEEN, true);
            verify(extractor, never()).extraer(correoNormal);
            verify(correoNormal, never()).setFlag(any(Flags.Flag.class), anyBoolean());
        }

        @Test
        void unCorreoRecibidoJustoAlArrancarSeProcesa() throws Exception {
            recibidoEn(comando, ARRANQUE);

            lectorCon(politica, comando).leerPendientes(recibidos::add);

            assertEquals(1, recibidos.size());
        }

        @Test
        void sinFechaDeRecepcionUsaLaFechaDeEnvio() throws Exception {
            when(correoNormal.getSentDate()).thenReturn(Date.from(ARRANQUE.minusSeconds(3600)));
            when(comando.getSentDate()).thenReturn(Date.from(ARRANQUE.plusSeconds(5)));

            lectorCon(politica, correoNormal, comando).leerPendientes(recibidos::add);

            assertEquals(1, recibidos.size());
            assertEquals("HELP[]", recibidos.get(0).asunto());
        }

        @Test
        void sinNingunaFechaSeProcesaParaNoPerderlo() throws Exception {
            lectorCon(politica, comando).leerPendientes(recibidos::add);

            assertEquals(1, recibidos.size());
        }

        @Test
        void alServidorLePideNoLeidosDesdeElDiaDelArranque() throws Exception {
            recibidoEn(comando, ARRANQUE.plusSeconds(1));

            lectorCon(politica, comando).leerPendientes(recibidos::add);

            AndTerm termino = assertInstanceOf(AndTerm.class, terminoBuscado());
            assertTrue(Arrays.stream(termino.getTerms()).anyMatch(FlagTerm.class::isInstance));
            assertTrue(Arrays.stream(termino.getTerms()).anyMatch(ReceivedDateTerm.class::isInstance));
        }

        @Test
        void cuentaSoloLosRecibidosDespuesDelArranque() throws Exception {
            recibidoEn(correoNormal, ARRANQUE.minusSeconds(1));
            recibidoEn(comando, ARRANQUE.plusSeconds(1));

            assertEquals(1, lectorCon(politica, correoNormal, comando).contarPendientes());
        }
    }

    private void recibidoEn(Message mensaje, Instant instante) throws Exception {
        when(mensaje.getReceivedDate()).thenReturn(Date.from(instante));
    }

    private SearchTerm terminoBuscado() throws Exception {
        ArgumentCaptor<SearchTerm> captor = ArgumentCaptor.forClass(SearchTerm.class);
        verify(bandeja).search(captor.capture());
        return captor.getValue();
    }
}
