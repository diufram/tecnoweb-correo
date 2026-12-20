package com.tecnoweb.correo.core.email;

import java.util.List;
import javax.mail.Folder;
import javax.mail.Message;
import javax.mail.MessagingException;

public interface PoliticaDeBuzon {
    List<Message> pendientes(Folder bandeja) throws MessagingException;

    int contarPendientes(Folder bandeja) throws MessagingException;

    void marcarComoProcesado(Message mensaje) throws MessagingException;

    boolean confirmarAlCerrar();
}
