package com.tecnoweb.correo.shared.infra.email;

import com.tecnoweb.correo.shared.core.command.AnalizadorLexico;
import com.tecnoweb.correo.shared.core.dto.ResponseDTO;
import com.tecnoweb.correo.shared.core.email.EmailMessage;
import com.tecnoweb.correo.shared.core.response.HtmlResponseRenderer;

public class HiloPOPServer {

    private final AnalizadorLexico analizadorLexico;
    private final HtmlResponseRenderer htmlResponseRenderer;

    public HiloPOPServer() {
        this.analizadorLexico = new AnalizadorLexico();
        this.htmlResponseRenderer = new HtmlResponseRenderer();
    }

    public boolean procesarCrearUsuario(MailCredentials credentials, EmailMessage emailMessage) {
        return responderSiProcesado(credentials, emailMessage, analizadorLexico.procesarCrearUsuario(emailMessage.getSubject(), emailMessage.getBody()));
    }

    public boolean procesarModificarUsuario(MailCredentials credentials, EmailMessage emailMessage) {
        return responderSiProcesado(credentials, emailMessage, analizadorLexico.procesarModificarUsuario(emailMessage.getSubject(), emailMessage.getBody()));
    }

    public boolean procesarDesactivarUsuario(MailCredentials credentials, EmailMessage emailMessage) {
        return responderSiProcesado(credentials, emailMessage, analizadorLexico.procesarDesactivarUsuario(emailMessage.getSubject(), emailMessage.getBody()));
    }

    public boolean procesarListarUsuarios(MailCredentials credentials, EmailMessage emailMessage) {
        return responderSiProcesado(credentials, emailMessage, analizadorLexico.procesarListarUsuarios(emailMessage.getSubject(), emailMessage.getBody()));
    }

    public boolean procesarCrearProducto(MailCredentials credentials, EmailMessage emailMessage) {
        return responderSiProcesado(credentials, emailMessage, analizadorLexico.procesarCrearProducto(emailMessage.getSubject(), emailMessage.getBody(), emailMessage.getFrom()));
    }

    public boolean procesarModificarProducto(MailCredentials credentials, EmailMessage emailMessage) {
        return responderSiProcesado(credentials, emailMessage, analizadorLexico.procesarModificarProducto(emailMessage.getSubject(), emailMessage.getBody(), emailMessage.getFrom()));
    }

    public boolean procesarDesactivarProducto(MailCredentials credentials, EmailMessage emailMessage) {
        return responderSiProcesado(credentials, emailMessage, analizadorLexico.procesarDesactivarProducto(emailMessage.getSubject(), emailMessage.getBody(), emailMessage.getFrom()));
    }

    public boolean procesarListarProductos(MailCredentials credentials, EmailMessage emailMessage) {
        return responderSiProcesado(credentials, emailMessage, analizadorLexico.procesarListarProductos(emailMessage.getSubject(), emailMessage.getBody()));
    }

    public boolean procesarListarProveedores(MailCredentials credentials, EmailMessage emailMessage) {
        return responderSiProcesado(credentials, emailMessage, analizadorLexico.procesarListarProveedores(emailMessage.getSubject(), emailMessage.getBody()));
    }

    public boolean procesarEnviarSolicitudCompra(MailCredentials credentials, EmailMessage emailMessage) {
        return responderSiProcesado(credentials, emailMessage, analizadorLexico.procesarEnviarSolicitudCompra(emailMessage.getSubject(), emailMessage.getBody(), emailMessage.getFrom()));
    }

    public boolean procesarEnviarContraOferta(MailCredentials credentials, EmailMessage emailMessage) {
        return responderSiProcesado(credentials, emailMessage, analizadorLexico.procesarEnviarContraOferta(emailMessage.getSubject(), emailMessage.getBody(), emailMessage.getFrom()));
    }

    public boolean procesarAprobarSolicitudCompra(MailCredentials credentials, EmailMessage emailMessage) {
        return responderSiProcesado(credentials, emailMessage, analizadorLexico.procesarAprobarSolicitudCompra(emailMessage.getSubject(), emailMessage.getBody(), emailMessage.getFrom()));
    }

    public boolean procesarRechazarSolicitudCompra(MailCredentials credentials, EmailMessage emailMessage) {
        return responderSiProcesado(credentials, emailMessage, analizadorLexico.procesarRechazarSolicitudCompra(emailMessage.getSubject(), emailMessage.getBody(), emailMessage.getFrom()));
    }

    public boolean procesarComprasPendientes(MailCredentials credentials, EmailMessage emailMessage) {
        return responderSiProcesado(credentials, emailMessage, analizadorLexico.procesarComprasPendientes(emailMessage.getSubject(), emailMessage.getBody(), emailMessage.getFrom()));
    }

    public boolean procesarHistorialAuditoria(MailCredentials credentials, EmailMessage emailMessage) {
        return responderSiProcesado(credentials, emailMessage, analizadorLexico.procesarHistorialAuditoria(emailMessage.getSubject(), emailMessage.getBody(), emailMessage.getFrom()));
    }

    public boolean procesarPedidoCompra(MailCredentials credentials, EmailMessage emailMessage) {
        return responderSiProcesado(credentials, emailMessage, analizadorLexico.procesarPedidoCompra(emailMessage.getSubject(), emailMessage.getBody(), emailMessage.getFrom()));
    }

    public String textoCuerpo(String emailTexto) {
        return emailTexto == null ? "" : emailTexto.trim();
    }

    private boolean responderSiProcesado(MailCredentials credentials, EmailMessage emailMessage, ResponseDTO response) {
        if (response == null) {
            return false;
        }

        String content = htmlResponseRenderer.renderResponse(response);
        SMTPService smtpService = new SMTPService(credentials);
        if (response.getError() != null) {
            smtpService.mensajeError(emailMessage.getFrom(), content);
        } else if (response.hasInlineImage()) {
            smtpService.mensajeConImagen(emailMessage.getFrom(), content, response.getInlineImageBase64(), response.getInlineImageContentId());
        } else {
            smtpService.mensaje(emailMessage.getFrom(), content);
        }
        return true;
    }
}
