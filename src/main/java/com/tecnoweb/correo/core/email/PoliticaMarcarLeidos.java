package com.tecnoweb.correo.core.email;

import java.time.Instant;
import java.util.Arrays;
import java.util.Date;
import java.util.List;
import java.util.Optional;
import javax.mail.FetchProfile;
import javax.mail.Flags;
import javax.mail.Folder;
import javax.mail.Message;
import javax.mail.MessagingException;
import javax.mail.search.AndTerm;
import javax.mail.search.ComparisonTerm;
import javax.mail.search.FlagTerm;
import javax.mail.search.ReceivedDateTerm;
import javax.mail.search.SearchTerm;

/**
 * Política para buzones IMAP: entrega los no leídos y los marca como leídos al procesarlos.
 * Con un instante {@code desde}, solo entrega los recibidos en el servidor a partir de ese momento (por ejemplo,
 * el arranque del servicio); los anteriores no se leen ni se tocan.
 * No decide qué es un comando; eso lo hace {@link ProcesadorDeCorreo}, igual para todos los proveedores.
 */
public class PoliticaMarcarLeidos implements PoliticaDeBuzon {
    private static final FlagTerm NO_LEIDOS = new FlagTerm(new Flags(Flags.Flag.SEEN), false);

    private final Optional<Instant> desde;

    /** Entrega todos los no leídos. */
    public PoliticaMarcarLeidos() {
        this.desde = Optional.empty();
    }

    /** Entrega solo los no leídos recibidos a partir de {@code desde}. */
    public PoliticaMarcarLeidos(Instant desde) {
        this.desde = Optional.of(desde);
    }

    public Optional<Instant> desde() {
        return desde;
    }

    @Override
    public List<Message> pendientes(Folder bandeja) throws MessagingException {
        Message[] candidatos = bandeja.search(terminoDeBusqueda());
        if (desde.isEmpty()) {
            return Arrays.asList(candidatos);
        }
        bandeja.fetch(candidatos, perfilDeFechas());
        return Arrays.stream(candidatos).filter(this::recibidoDesdeElInicio).toList();
    }

    @Override
    public int contarPendientes(Folder bandeja) throws MessagingException {
        return pendientes(bandeja).size();
    }

    @Override
    public void marcarComoProcesado(Message mensaje) throws MessagingException {
        mensaje.setFlag(Flags.Flag.SEEN, true);
    }

    @Override
    public boolean confirmarAlCerrar() {
        return false;
    }

    /**
     * En el servidor, el SINCE de IMAP solo compara por día: descarta los días anteriores y el filtro exacto por
     * hora se hace después con {@link #recibidoDesdeElInicio}.
     */
    private SearchTerm terminoDeBusqueda() {
        return desde.<SearchTerm>map(inicio -> new AndTerm(NO_LEIDOS,
                new ReceivedDateTerm(ComparisonTerm.GE, Date.from(inicio)))).orElse(NO_LEIDOS);
    }

    private boolean recibidoDesdeElInicio(Message mensaje) {
        try {
            Date fecha = mensaje.getReceivedDate() != null ? mensaje.getReceivedDate() : mensaje.getSentDate();
            return fecha == null || !fecha.toInstant().isBefore(desde.orElseThrow());
        } catch (MessagingException ex) {
            return true;
        }
    }

    private static FetchProfile perfilDeFechas() {
        FetchProfile perfil = new FetchProfile();
        perfil.add(FetchProfile.Item.ENVELOPE);
        return perfil;
    }
}
