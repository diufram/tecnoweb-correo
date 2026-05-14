package com.tecnoweb.correo.shared.core.application;

import com.tecnoweb.correo.dato.CommandDTO;
import com.tecnoweb.correo.dato.CredentialDTO;
import com.tecnoweb.correo.shared.core.command.CommandDispatcher;
import com.tecnoweb.correo.shared.core.command.CommandParser;
import com.tecnoweb.correo.shared.core.email.EmailMessage;

public class EmailCommandApplicationService {

    private final CommandParser commandParser;
    private final CommandDispatcher commandDispatcher;

    public EmailCommandApplicationService() {
        this.commandParser = new CommandParser();
        this.commandDispatcher = new CommandDispatcher();
    }

    public void process(CredentialDTO credentialDTO, EmailMessage emailMessage) {
        CommandDTO command = commandParser.parse(emailMessage.getSubject());
        commandDispatcher.dispatch(credentialDTO, emailMessage, command);
    }
}
