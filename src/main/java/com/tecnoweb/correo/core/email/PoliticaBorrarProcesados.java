package com.tecnoweb.correo.core.email;

import java.util.Arrays;
import java.util.List;
import javax.mail.Flags;
import javax.mail.Folder;
import javax.mail.Message;
import javax.mail.MessagingException;

public class PoliticaBorrarProcesados implements PoliticaDeBuzon {
    @Override
    public List<Message> pendientes(Folder bandeja) throws MessagingException {
        return Arrays.stream(bandeja.getMessages()).filter(mensaje -> !estaBorrado(mensaje)).toList();
    }

    @Override
    public int contarPendientes(Folder bandeja) throws MessagingException {
        return bandeja.getMessageCount();
    }

    @Override
    public void marcarComoProcesado(Message mensaje) throws MessagingException {
        mensaje.setFlag(Flags.Flag.DELETED, true);
    }

    @Override
    public boolean confirmarAlCerrar() {
        return true;
    }

    private boolean estaBorrado(Message mensaje) {
        try {
            return mensaje.isSet(Flags.Flag.DELETED);
        } catch (MessagingException ex) {
            return false;
        }
    }
}
