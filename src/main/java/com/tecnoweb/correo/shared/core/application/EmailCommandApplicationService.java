package com.tecnoweb.correo.shared.core.application;

import com.tecnoweb.correo.shared.core.email.EmailMessage;
import com.tecnoweb.correo.shared.core.response.HtmlResponseRenderer;
import com.tecnoweb.correo.shared.infra.email.HiloPOPServer;
import com.tecnoweb.correo.shared.infra.email.MailCredentials;
import com.tecnoweb.correo.shared.infra.email.SMTPService;

public class EmailCommandApplicationService {

    private final HiloPOPServer hiloPOPServer;
    private final HtmlResponseRenderer htmlResponseRenderer;

    public EmailCommandApplicationService() {
        this.hiloPOPServer = new HiloPOPServer();
        this.htmlResponseRenderer = new HtmlResponseRenderer();
    }

    public void process(MailCredentials credentials, EmailMessage emailMessage) {
        if (hiloPOPServer.procesarCrearUsuario(credentials, emailMessage)) {
            return;
        }

        if (hiloPOPServer.procesarCrearProducto(credentials, emailMessage)) {
            return;
        }

        if (hiloPOPServer.procesarModificarUsuario(credentials, emailMessage)) {
            return;
        }

        if (hiloPOPServer.procesarModificarProducto(credentials, emailMessage)) {
            return;
        }

        if (hiloPOPServer.procesarDesactivarUsuario(credentials, emailMessage)) {
            return;
        }

        if (hiloPOPServer.procesarDesactivarProducto(credentials, emailMessage)) {
            return;
        }

        if (hiloPOPServer.procesarListarUsuarios(credentials, emailMessage)) {
            return;
        }

        if (hiloPOPServer.procesarListarProductos(credentials, emailMessage)) {
            return;
        }

        if (hiloPOPServer.procesarListarProveedores(credentials, emailMessage)) {
            return;
        }

        if (hiloPOPServer.procesarEnviarSolicitudCompra(credentials, emailMessage)) {
            return;
        }

        if (hiloPOPServer.procesarEnviarContraOferta(credentials, emailMessage)) {
            return;
        }

        if (hiloPOPServer.procesarAprobarSolicitudCompra(credentials, emailMessage)) {
            return;
        }

        if (hiloPOPServer.procesarRechazarSolicitudCompra(credentials, emailMessage)) {
            return;
        }

        if (hiloPOPServer.procesarComprasPendientes(credentials, emailMessage)) {
            return;
        }

        if (hiloPOPServer.procesarHistorialAuditoria(credentials, emailMessage)) {
            return;
        }

        if (hiloPOPServer.procesarPedidoCompra(credentials, emailMessage)) {
            return;
        }

        SMTPService smtpService = new SMTPService(credentials);
        String commandText = firstNotBlank(emailMessage.getSubject(), emailMessage.getBody());
        String normalized = normalizeCommand(commandText);
        if ("START[];".equalsIgnoreCase(normalized)) {
            smtpService.mensaje(emailMessage.getFrom(), htmlResponseRenderer.renderStart());
            return;
        }
        if ("HELP[];".equalsIgnoreCase(normalized)) {
            smtpService.mensaje(emailMessage.getFrom(), htmlResponseRenderer.renderHelp());
            return;
        }

        smtpService.mensajeError(emailMessage.getFrom(), htmlResponseRenderer.renderInvalidCommand(commandText));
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
