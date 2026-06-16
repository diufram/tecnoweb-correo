package com.tecnoweb.correo.shared.infra.email;

import com.tecnoweb.correo.modules.productos.ProductoController;
import com.tecnoweb.correo.modules.usuarios.UsuarioController;
import com.tecnoweb.correo.shared.core.command.AnalizadorLexico;
import com.tecnoweb.correo.shared.core.dto.CommandDTO;
import com.tecnoweb.correo.shared.core.dto.ResponseDTO;
import com.tecnoweb.correo.shared.core.email.EmailMessage;
import com.tecnoweb.correo.shared.core.response.HtmlResponseRenderer;

public class HiloPOPServer {

    private final AnalizadorLexico analizadorLexico;
    private final UsuarioController usuarioController;
    private final ProductoController productoController;
    private final HtmlResponseRenderer htmlResponseRenderer;

    public HiloPOPServer() {
        this.analizadorLexico = new AnalizadorLexico();
        this.usuarioController = new UsuarioController();
        this.productoController = new ProductoController();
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

    public boolean procesarModificarUsuario(MailCredentials credentials, EmailMessage emailMessage) {
        CommandDTO command = comandoModificarUsuario(emailMessage);
        if (command == null) {
            return false;
        }

        Long id = getId(command.getAttributesValue());
        ResponseDTO response = usuarioController.modificar(id, command.getAttributesValue());
        String content = htmlResponseRenderer.renderResponse(response);
        SMTPService smtpService = new SMTPService(credentials);
        if (response.getError() != null) {
            smtpService.mensajeError(emailMessage.getFrom(), content);
        } else {
            smtpService.mensaje(emailMessage.getFrom(), content);
        }
        return true;
    }

    public boolean procesarDesactivarUsuario(MailCredentials credentials, EmailMessage emailMessage) {
        CommandDTO command = comandoDesactivarUsuario(emailMessage);
        if (command == null) {
            return false;
        }

        ResponseDTO response = usuarioController.desactivar(getId(command.getAttributesValue()));
        String content = htmlResponseRenderer.renderResponse(response);
        SMTPService smtpService = new SMTPService(credentials);
        if (response.getError() != null) {
            smtpService.mensajeError(emailMessage.getFrom(), content);
        } else {
            smtpService.mensaje(emailMessage.getFrom(), content);
        }
        return true;
    }

    public boolean procesarDesactivarProducto(MailCredentials credentials, EmailMessage emailMessage) {
        CommandDTO command = comandoDesactivarProducto(emailMessage);
        if (command == null) {
            return false;
        }

        ResponseDTO response = productoController.desactivar(getId(command.getAttributesValue()), emailMessage.getFrom());
        String content = htmlResponseRenderer.renderResponse(response);
        SMTPService smtpService = new SMTPService(credentials);
        if (response.getError() != null) {
            smtpService.mensajeError(emailMessage.getFrom(), content);
        } else {
            smtpService.mensaje(emailMessage.getFrom(), content);
        }
        return true;
    }

    public boolean procesarListarUsuarios(MailCredentials credentials, EmailMessage emailMessage) {
        CommandDTO command = comandoListarUsuarios(emailMessage);
        if (command == null) {
            return false;
        }

        ResponseDTO response = usuarioController.listarUsuarios();
        String content = htmlResponseRenderer.renderResponse(response);
        SMTPService smtpService = new SMTPService(credentials);
        if (response.getError() != null) {
            smtpService.mensajeError(emailMessage.getFrom(), content);
        } else {
            smtpService.mensaje(emailMessage.getFrom(), content);
        }
        return true;
    }

    public boolean procesarListarProductos(MailCredentials credentials, EmailMessage emailMessage) {
        CommandDTO command = comandoListarProductos(emailMessage);
        if (command == null) {
            return false;
        }

        ResponseDTO response = productoController.listarProductos();
        String content = htmlResponseRenderer.renderResponse(response);
        SMTPService smtpService = new SMTPService(credentials);
        if (response.getError() != null) {
            smtpService.mensajeError(emailMessage.getFrom(), content);
        } else {
            smtpService.mensaje(emailMessage.getFrom(), content);
        }
        return true;
    }

    public boolean procesarCrearProducto(MailCredentials credentials, EmailMessage emailMessage) {
        CommandDTO command = comandoCrearProducto(emailMessage);
        if (command == null) {
            return false;
        }

        ResponseDTO response = productoController.crear(command.getAttributesValue(), emailMessage.getFrom());
        String content = htmlResponseRenderer.renderResponse(response);
        SMTPService smtpService = new SMTPService(credentials);
        if (response.getError() != null) {
            smtpService.mensajeError(emailMessage.getFrom(), content);
        } else {
            smtpService.mensaje(emailMessage.getFrom(), content);
        }
        return true;
    }

    public boolean procesarModificarProducto(MailCredentials credentials, EmailMessage emailMessage) {
        CommandDTO command = comandoModificarProducto(emailMessage);
        if (command == null) {
            return false;
        }

        ResponseDTO response = productoController.modificar(getId(command.getAttributesValue()), command.getAttributesValue(), emailMessage.getFrom());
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

    public ResponseDTO crearProducto(String emailTexto) {
        CommandDTO command = analizadorLexico.crear(textoCuerpo(emailTexto));
        if (command == null || !"INSERT".equalsIgnoreCase(command.getCommand()) || !isProductos(command)) {
            return new ResponseDTO("Crear producto", null, "Comando invalido para crear producto");
        }
        return productoController.crear(command.getAttributesValue());
    }

    public ResponseDTO modificarProducto(String emailTexto) {
        CommandDTO command = analizadorLexico.modificar(textoCuerpo(emailTexto));
        if (command == null || !"UPDATE".equalsIgnoreCase(command.getCommand()) || !isProductos(command)) {
            return new ResponseDTO("Modificar producto", null, "Comando invalido para modificar producto");
        }
        return productoController.modificar(getId(command.getAttributesValue()), command.getAttributesValue(), null);
    }

    public ResponseDTO modificarUsuario(String emailTexto) {
        CommandDTO command = analizadorLexico.modificar(textoCuerpo(emailTexto));
        if (command == null || !"UPDATE".equalsIgnoreCase(command.getCommand()) || !isUsuarios(command)) {
            return new ResponseDTO("Modificar usuario", null, "Comando invalido para modificar usuario");
        }
        return usuarioController.modificar(getId(command.getAttributesValue()), command.getAttributesValue());
    }

    public ResponseDTO desactivarUsuario(String emailTexto) {
        CommandDTO command = analizadorLexico.desactivar(textoCuerpo(emailTexto));
        if (command == null || !"DELETE".equalsIgnoreCase(command.getCommand()) || !isUsuarios(command)) {
            return new ResponseDTO("Desactivar usuario", null, "Comando invalido para desactivar usuario");
        }
        return usuarioController.desactivar(getId(command.getAttributesValue()));
    }

    public ResponseDTO desactivarProducto(String emailTexto) {
        CommandDTO command = analizadorLexico.desactivar(textoCuerpo(emailTexto));
        if (command == null || !"DELETE".equalsIgnoreCase(command.getCommand()) || !isProductos(command)) {
            return new ResponseDTO("Desactivar producto", null, "Comando invalido para desactivar producto");
        }
        return productoController.desactivar(getId(command.getAttributesValue()), null);
    }

    public ResponseDTO listarUsuarios(String emailTexto) {
        CommandDTO command = analizadorLexico.listarUsuarios(textoCuerpo(emailTexto));
        if (command == null || !"LIST".equalsIgnoreCase(command.getCommand()) || !isUsuarios(command)) {
            return new ResponseDTO("Lista de usuarios", null, "Comando invalido para listar usuarios");
        }
        return usuarioController.listarUsuarios();
    }

    public ResponseDTO listarProductos(String emailTexto) {
        CommandDTO command = analizadorLexico.listarProductos(textoCuerpo(emailTexto));
        if (command == null || !"LIST".equalsIgnoreCase(command.getCommand()) || !isProductos(command)) {
            return new ResponseDTO("Lista de productos", null, "Comando invalido para listar productos");
        }
        return productoController.listarProductos();
    }

    public String textoCuerpo(String emailTexto) {
        return emailTexto == null ? "" : emailTexto.trim();
    }

    private boolean isUsuarios(CommandDTO command) {
        String[] parameters = command.getParameters();
        return parameters != null && parameters.length > 0 && "usuarios".equalsIgnoreCase(parameters[0]);
    }

    private boolean isProductos(CommandDTO command) {
        String[] parameters = command.getParameters();
        return parameters != null && parameters.length > 0 && "productos".equalsIgnoreCase(parameters[0]);
    }

    private CommandDTO comandoCrearUsuario(EmailMessage emailMessage) {
        CommandDTO command = analizadorLexico.sintaxisComando(textoCuerpo(emailMessage.getSubject()));
        if (isCrearUsuario(command)) {
            return command;
        }

        command = analizadorLexico.sintaxisComando(textoCuerpo(emailMessage.getBody()));
        return isCrearUsuario(command) ? command : null;
    }

    private CommandDTO comandoCrearProducto(EmailMessage emailMessage) {
        CommandDTO command = analizadorLexico.sintaxisComando(textoCuerpo(emailMessage.getSubject()));
        if (isCrearProducto(command)) {
            return command;
        }

        command = analizadorLexico.sintaxisComando(textoCuerpo(emailMessage.getBody()));
        return isCrearProducto(command) ? command : null;
    }

    private CommandDTO comandoModificarProducto(EmailMessage emailMessage) {
        CommandDTO command = analizadorLexico.sintaxisComando(textoCuerpo(emailMessage.getSubject()));
        if (isModificarProducto(command)) {
            return command;
        }

        command = analizadorLexico.sintaxisComando(textoCuerpo(emailMessage.getBody()));
        return isModificarProducto(command) ? command : null;
    }

    private CommandDTO comandoModificarUsuario(EmailMessage emailMessage) {
        CommandDTO command = analizadorLexico.sintaxisComando(textoCuerpo(emailMessage.getSubject()));
        if (isModificarUsuario(command)) {
            return command;
        }

        command = analizadorLexico.sintaxisComando(textoCuerpo(emailMessage.getBody()));
        return isModificarUsuario(command) ? command : null;
    }

    private CommandDTO comandoDesactivarUsuario(EmailMessage emailMessage) {
        CommandDTO command = analizadorLexico.sintaxisComando(textoCuerpo(emailMessage.getSubject()));
        if (isDesactivarUsuario(command)) {
            return command;
        }

        command = analizadorLexico.sintaxisComando(textoCuerpo(emailMessage.getBody()));
        return isDesactivarUsuario(command) ? command : null;
    }

    private CommandDTO comandoDesactivarProducto(EmailMessage emailMessage) {
        CommandDTO command = analizadorLexico.sintaxisComando(textoCuerpo(emailMessage.getSubject()));
        if (isDesactivarProducto(command)) {
            return command;
        }

        command = analizadorLexico.sintaxisComando(textoCuerpo(emailMessage.getBody()));
        return isDesactivarProducto(command) ? command : null;
    }

    private CommandDTO comandoListarUsuarios(EmailMessage emailMessage) {
        CommandDTO command = analizadorLexico.sintaxisComando(textoCuerpo(emailMessage.getSubject()));
        if (isListarUsuarios(command)) {
            return command;
        }

        command = analizadorLexico.sintaxisComando(textoCuerpo(emailMessage.getBody()));
        return isListarUsuarios(command) ? command : null;
    }

    private CommandDTO comandoListarProductos(EmailMessage emailMessage) {
        CommandDTO command = analizadorLexico.sintaxisComando(textoCuerpo(emailMessage.getSubject()));
        if (isListarProductos(command)) {
            return command;
        }

        command = analizadorLexico.sintaxisComando(textoCuerpo(emailMessage.getBody()));
        return isListarProductos(command) ? command : null;
    }

    private boolean isCrearUsuario(CommandDTO command) {
        return command != null && "INSERT".equalsIgnoreCase(command.getCommand()) && isUsuarios(command);
    }

    private boolean isCrearProducto(CommandDTO command) {
        return command != null && "INSERT".equalsIgnoreCase(command.getCommand()) && isProductos(command);
    }

    private boolean isModificarProducto(CommandDTO command) {
        return command != null && "UPDATE".equalsIgnoreCase(command.getCommand()) && isProductos(command);
    }

    private boolean isModificarUsuario(CommandDTO command) {
        return command != null && "UPDATE".equalsIgnoreCase(command.getCommand()) && isUsuarios(command);
    }

    private boolean isDesactivarUsuario(CommandDTO command) {
        return command != null && "DELETE".equalsIgnoreCase(command.getCommand()) && isUsuarios(command);
    }

    private boolean isDesactivarProducto(CommandDTO command) {
        return command != null && "DELETE".equalsIgnoreCase(command.getCommand()) && isProductos(command);
    }

    private boolean isListarUsuarios(CommandDTO command) {
        return command != null && "LIST".equalsIgnoreCase(command.getCommand()) && isUsuarios(command);
    }

    private boolean isListarProductos(CommandDTO command) {
        return command != null && "LIST".equalsIgnoreCase(command.getCommand()) && isProductos(command);
    }

    private Long getId(String[][] data) {
        if (data == null) {
            return null;
        }
        for (String[] pair : data) {
            if (pair != null && pair.length >= 2 && "id".equalsIgnoreCase(pair[0])) {
                try {
                    return Long.parseLong(pair[1]);
                } catch (NumberFormatException e) {
                    return null;
                }
            }
        }
        return null;
    }
}
