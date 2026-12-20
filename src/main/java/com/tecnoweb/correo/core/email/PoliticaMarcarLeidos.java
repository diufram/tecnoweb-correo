package com.tecnoweb.correo.core.email;

import java.util.Arrays;
import java.util.List;
import java.util.function.Predicate;
import javax.mail.FetchProfile;
import javax.mail.Flags;
import javax.mail.Folder;
import javax.mail.Message;
import javax.mail.MessagingException;
import javax.mail.search.FlagTerm;

public class PoliticaMarcarLeidos implements PoliticaDeBuzon {
    private static final FlagTerm NO_LEIDOS = new FlagTerm(new Flags(Flags.Flag.SEEN), false);

    private final Predicate<String> esAsuntoDeComando;
    private final ExtractorCorreo extractor;

    public PoliticaMarcarLeidos(Predicate<String> esAsuntoDeComando, ExtractorCorreo extractor) {
        this.esAsuntoDeComando = esAsuntoDeComando;
        this.extractor = extractor;
    }

    @Override
    public List<Message> pendientes(Folder bandeja) throws MessagingException {
        Message[] sinLeer = bandeja.search(NO_LEIDOS);
        bandeja.fetch(sinLeer, perfilDeAsuntos());
        return Arrays.stream(sinLeer).filter(this::tieneAsuntoDeComando).toList();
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

    private static FetchProfile perfilDeAsuntos() {
        FetchProfile perfil = new FetchProfile();
        perfil.add(FetchProfile.Item.ENVELOPE);
        perfil.add("Subject");
        return perfil;
    }

    private boolean tieneAsuntoDeComando(Message mensaje) {
        try {
            return esAsuntoDeComando.test(extractor.extraerAsunto(mensaje));
        } catch (MessagingException ex) {
            return false;
        }
    }
}
