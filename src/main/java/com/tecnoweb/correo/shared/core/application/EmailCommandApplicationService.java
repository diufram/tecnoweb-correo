package com.tecnoweb.correo.shared.core.application;

import com.tecnoweb.correo.shared.core.command.CommandDispatcher;
import com.tecnoweb.correo.shared.core.command.CommandParser;
import com.tecnoweb.correo.shared.core.dto.CommandDTO;
import com.tecnoweb.correo.shared.core.email.EmailMessage;
import com.tecnoweb.correo.shared.infra.email.HiloPOPServer;
import com.tecnoweb.correo.shared.infra.email.MailCredentials;

public class EmailCommandApplicationService {

    private final CommandParser commandParser;
    private final CommandDispatcher commandDispatcher;
    private final HiloPOPServer hiloPOPServer;

    public EmailCommandApplicationService() {
        this.commandParser = new CommandParser();
        this.commandDispatcher = new CommandDispatcher();
        this.hiloPOPServer = new HiloPOPServer();
    }

    public void process(MailCredentials credentials, EmailMessage emailMessage) {
        if (hiloPOPServer.procesarCrearUsuario(credentials, emailMessage)) {
            return;
        }

        if (hiloPOPServer.procesarModificarUsuario(credentials, emailMessage)) {
            return;
        }

        if (hiloPOPServer.procesarDesactivarUsuario(credentials, emailMessage)) {
            return;
        }

        if (hiloPOPServer.procesarListarUsuarios(credentials, emailMessage)) {
            return;
        }

        CommandDTO command = commandParser.parse(emailMessage.getSubject());
        commandDispatcher.dispatch(credentials, emailMessage, command);
    }
}
