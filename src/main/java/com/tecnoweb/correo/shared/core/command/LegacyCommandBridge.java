package com.tecnoweb.correo.shared.core.command;

import com.tecnoweb.correo.dato.CredentialDTO;
import com.tecnoweb.correo.dato.MessageDTO;
import com.tecnoweb.correo.handler.HanddlerMessage;
import com.tecnoweb.correo.shared.core.email.EmailMessage;

public class LegacyCommandBridge {

    public void handle(CredentialDTO credentialDTO, EmailMessage emailMessage) {
        MessageDTO dto = new MessageDTO(emailMessage.getFrom(), emailMessage.getSubject());
        HanddlerMessage legacyHandler = new HanddlerMessage(credentialDTO, dto);
        legacyHandler.responderMensaje();
    }
}
