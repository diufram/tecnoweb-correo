package com.tecnoweb.correo.shared.core.application;

import com.tecnoweb.correo.shared.core.email.EmailMessage;
import com.tecnoweb.correo.shared.core.response.HtmlResponseRenderer;
import com.tecnoweb.correo.shared.infra.email.HiloPOPServer;
import com.tecnoweb.correo.shared.infra.email.MailCredentials;
import com.tecnoweb.correo.shared.infra.email.SMTPService;
import com.tecnoweb.correo.shared.infra.security.EmailAuthorizationService;

public class EmailCommandApplicationService {

    private final HiloPOPServer hiloPOPServer;
    private final HtmlResponseRenderer htmlResponseRenderer;
    private final EmailAuthorizationService emailAuthorizationService;

    public EmailCommandApplicationService() {
        this.hiloPOPServer = new HiloPOPServer();
        this.htmlResponseRenderer = new HtmlResponseRenderer();
        this.emailAuthorizationService = new EmailAuthorizationService();
    }

    public boolean process(MailCredentials credentials, EmailMessage emailMessage) {
        SMTPService smtpService = new SMTPService(credentials);
        if (!emailAuthorizationService.isRegisteredSender(emailMessage.getFrom())) {
            smtpService.mensajeError(
                    emailMessage.getFrom(),
                    htmlResponseRenderer.renderError("Correo no autorizado. El remitente no esta registrado en el sistema.")
            );
            return false;
        }

        if (hiloPOPServer.procesarCrearUsuario(credentials, emailMessage)) {
            return true;
        }

        if (hiloPOPServer.procesarCrearProducto(credentials, emailMessage)) {
            return true;
        }

        if (hiloPOPServer.procesarModificarUsuario(credentials, emailMessage)) {
            return true;
        }

        if (hiloPOPServer.procesarModificarProducto(credentials, emailMessage)) {
            return true;
        }

        if (hiloPOPServer.procesarDesactivarUsuario(credentials, emailMessage)) {
            return true;
        }

        if (hiloPOPServer.procesarDesactivarProducto(credentials, emailMessage)) {
            return true;
        }

        if (hiloPOPServer.procesarListarUsuarios(credentials, emailMessage)) {
            return true;
        }

        if (hiloPOPServer.procesarListarProductos(credentials, emailMessage)) {
            return true;
        }

        if (hiloPOPServer.procesarListarProveedores(credentials, emailMessage)) {
            return true;
        }

        if (hiloPOPServer.procesarEnviarSolicitudCompra(credentials, emailMessage)) {
            return true;
        }

        if (hiloPOPServer.procesarEnviarContraOferta(credentials, emailMessage)) {
            return true;
        }

        if (hiloPOPServer.procesarAprobarSolicitudCompra(credentials, emailMessage)) {
            return true;
        }

        if (hiloPOPServer.procesarRechazarSolicitudCompra(credentials, emailMessage)) {
            return true;
        }

        if (hiloPOPServer.procesarComprasPendientes(credentials, emailMessage)) {
            return true;
        }

        if (hiloPOPServer.procesarHistorialAuditoria(credentials, emailMessage)) {
            return true;
        }

        if (hiloPOPServer.procesarPedidoCompra(credentials, emailMessage)) {
            return true;
        }

        String commandText = firstNotBlank(emailMessage.getSubject(), emailMessage.getBody());
        String normalized = normalizeCommand(commandText);
        if ("START[];".equalsIgnoreCase(normalized)) {
            smtpService.mensaje(emailMessage.getFrom(), htmlResponseRenderer.renderStart());
            return true;
        }
        if ("HELP[];".equalsIgnoreCase(normalized)) {
            smtpService.mensaje(emailMessage.getFrom(), htmlResponseRenderer.renderHelp());
            return true;
        }

        smtpService.mensajeError(emailMessage.getFrom(), htmlResponseRenderer.renderInvalidCommand(commandText));
        return true;
    }

    private String firstNotBlank(String first, String second) {
        if (first != null && !first.isBlank()) {
            return first;
        }
        return second == null ? "" : second;
    }

    private String normalizeCommand(String commandText) {
        String normalized = commandText == null ? "" : commandText.trim();
        return normalized.endsWith(";") ? normalized : normalized + ";";
    }
}
