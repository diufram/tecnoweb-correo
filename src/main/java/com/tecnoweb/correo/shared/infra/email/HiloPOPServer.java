package com.tecnoweb.correo.shared.infra.email;

import com.tecnoweb.correo.modules.usuarios.UsuarioController;
import com.tecnoweb.correo.shared.core.command.AnalizadorLexico;
import com.tecnoweb.correo.shared.core.dto.CommandDTO;
import com.tecnoweb.correo.shared.core.dto.ResponseDTO;
import com.tecnoweb.correo.shared.core.email.EmailMessage;
import com.tecnoweb.correo.shared.core.response.HtmlResponseRenderer;

public class HiloPOPServer {

    private final AnalizadorLexico analizadorLexico;
    private final UsuarioController usuarioController;
    private final HtmlResponseRenderer htmlResponseRenderer;

    public HiloPOPServer() {
        this.analizadorLexico = new AnalizadorLexico();
        this.usuarioController = new UsuarioController();
        this.htmlResponseRenderer = new HtmlResponseRenderer();
    }

    public boolean procesarCrearUsuario(MailCredentials credentials, EmailMessage emailMessage) {
        CommandDTO command = comandoCrearUsuario(emailMessage);
        if (command == null) {
            return false;
        }

        ResponseDTO response = usuarioController.crear(command.getAttributesValue());
        String content = htmlResponseRenderer.renderResponse(response);
        SMTPService smtpService = new SMTPService(credentials);
        if (response.getError() != null) {
            smtpService.mensajeError(emailMessage.getFrom(), content);
        } else {
            smtpService.mensaje(emailMessage.getFrom(), content);
        }
        return true;
    }

    public ResponseDTO crearUsuario(String emailTexto) {
        CommandDTO command = analizadorLexico.crear(textoCuerpo(emailTexto));
        if (command == null || !"INSERT".equalsIgnoreCase(command.getCommand()) || !isUsuarios(command)) {
            return new ResponseDTO("Crear usuario", null, "Comando invalido para crear usuario");
        }
        return usuarioController.crear(command.getAttributesValue());
    }

    public String textoCuerpo(String emailTexto) {
        return emailTexto == null ? "" : emailTexto.trim();
    }

    private boolean isUsuarios(CommandDTO command) {
        String[] parameters = command.getParameters();
        return parameters != null && parameters.length > 0 && "usuarios".equalsIgnoreCase(parameters[0]);
    }

    private CommandDTO comandoCrearUsuario(EmailMessage emailMessage) {
        CommandDTO command = analizadorLexico.sintaxisComando(textoCuerpo(emailMessage.getSubject()));
        if (isCrearUsuario(command)) {
            return command;
        }

        command = analizadorLexico.sintaxisComando(textoCuerpo(emailMessage.getBody()));
        return isCrearUsuario(command) ? command : null;
    }

    private boolean isCrearUsuario(CommandDTO command) {
        return command != null && "INSERT".equalsIgnoreCase(command.getCommand()) && isUsuarios(command);
    }
}
