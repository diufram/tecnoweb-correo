package com.tecnoweb.correo.shared.core.command;

import com.tecnoweb.correo.modules.clientes.ClienteService;
import com.tecnoweb.correo.modules.inventarios.InventarioService;
import com.tecnoweb.correo.modules.lotes.LoteService;
import com.tecnoweb.correo.modules.productos.ProductoService;
import com.tecnoweb.correo.shared.core.dto.CommandDTO;
import com.tecnoweb.correo.shared.core.dto.ResponseDTO;
import com.tecnoweb.correo.shared.core.email.EmailMessage;
import com.tecnoweb.correo.shared.core.response.HtmlResponseRenderer;
import com.tecnoweb.correo.shared.infra.email.MailCredentials;
import com.tecnoweb.correo.shared.infra.email.SmtpSocketClient;

public class CommandDispatcher {

    private final HtmlResponseRenderer htmlRenderer;
    private final ClienteService clienteService;
    private final ProductoService productoService;
    private final LoteService loteService;
    private final InventarioService inventarioService;

    public CommandDispatcher() {
        this.htmlRenderer = new HtmlResponseRenderer();
        this.clienteService = new ClienteService();
        this.productoService = new ProductoService();
        this.loteService = new LoteService();
        this.inventarioService = new InventarioService();
    }

    public void dispatch(MailCredentials credentials, EmailMessage emailMessage, CommandDTO command) {
        String commandName = command == null ? "ERROR" : command.getCommand();
        SmtpSocketClient smtp = new SmtpSocketClient(credentials);

        switch (commandName) {
            case "START":
                smtp.sendEmail(emailMessage.getFrom(), "START", htmlRenderer.renderStart());
                return;
            case "HELP":
                smtp.sendEmail(emailMessage.getFrom(), "HELP", htmlRenderer.renderHelp());
                return;
            case "ERROR":
                smtp.sendEmail(emailMessage.getFrom(), "ERROR", htmlRenderer.renderInvalidCommand(emailMessage.getSubject()));
                return;
            case "LIST":
                if (isClientes(command)) {
                    ResponseDTO listResponse;
                    if (command.getParameters() != null && command.getParameters().length > 1) {
                        listResponse = clienteService.listAtr(command.getAttributesName(), command.getAttributesNameToString());
                    } else {
                        listResponse = clienteService.all();
                    }
                    smtp.sendEmail(emailMessage.getFrom(), listResponse.getTitle(), htmlRenderer.renderResponse(listResponse));
                    return;
                }
                if (isProductos(command)) {
                    ResponseDTO listResponse = hasAttributeSelection(command)
                            ? productoService.listAtr(command.getAttributesName())
                            : productoService.all();
                    smtp.sendEmail(emailMessage.getFrom(), listResponse.getTitle(), htmlRenderer.renderResponse(listResponse));
                    return;
                }
                if (isLotes(command)) {
                    ResponseDTO listResponse = hasAttributeSelection(command)
                            ? loteService.listAtr(command.getAttributesName())
                            : loteService.all();
                    smtp.sendEmail(emailMessage.getFrom(), listResponse.getTitle(), htmlRenderer.renderResponse(listResponse));
                    return;
                }
                if (isInventarios(command)) {
                    ResponseDTO listResponse = hasAttributeSelection(command)
                            ? inventarioService.listAtr(command.getAttributesName())
                            : inventarioService.all();
                    smtp.sendEmail(emailMessage.getFrom(), listResponse.getTitle(), htmlRenderer.renderResponse(listResponse));
                    return;
                }
                break;
            case "SHOW":
                if (isClientes(command)) {
                    ResponseDTO showResponse = clienteService.find(command.getAttributesValue());
                    smtp.sendEmail(emailMessage.getFrom(), showResponse.getTitle(), htmlRenderer.renderResponse(showResponse));
                    return;
                }
                if (isProductos(command)) {
                    ResponseDTO showResponse = productoService.find(command.getAttributesValue());
                    smtp.sendEmail(emailMessage.getFrom(), showResponse.getTitle(), htmlRenderer.renderResponse(showResponse));
                    return;
                }
                if (isLotes(command)) {
                    ResponseDTO showResponse = loteService.find(command.getAttributesValue());
                    smtp.sendEmail(emailMessage.getFrom(), showResponse.getTitle(), htmlRenderer.renderResponse(showResponse));
                    return;
                }
                if (isInventarios(command)) {
                    ResponseDTO showResponse = inventarioService.find(command.getAttributesValue());
                    smtp.sendEmail(emailMessage.getFrom(), showResponse.getTitle(), htmlRenderer.renderResponse(showResponse));
                    return;
                }
                break;
            case "INSERT":
                if (isClientes(command)) {
                    ResponseDTO createResponse = clienteService.create(command.getAttributesValue());
                    smtp.sendEmail(emailMessage.getFrom(), createResponse.getTitle(), htmlRenderer.renderResponse(createResponse));
                    return;
                }
                if (isProductos(command)) {
                    ResponseDTO createResponse = productoService.create(command.getAttributesValue());
                    smtp.sendEmail(emailMessage.getFrom(), createResponse.getTitle(), htmlRenderer.renderResponse(createResponse));
                    return;
                }
                if (isLotes(command)) {
                    ResponseDTO createResponse = loteService.create(command.getAttributesValue());
                    smtp.sendEmail(emailMessage.getFrom(), createResponse.getTitle(), htmlRenderer.renderResponse(createResponse));
                    return;
                }
                if (isInventarios(command)) {
                    ResponseDTO createResponse = inventarioService.create(command.getAttributesValue());
                    smtp.sendEmail(emailMessage.getFrom(), createResponse.getTitle(), htmlRenderer.renderResponse(createResponse));
                    return;
                }
                break;
            case "UPDATE":
                if (isClientes(command)) {
                    ResponseDTO updateResponse = clienteService.update(command.getAttributesValue());
                    smtp.sendEmail(emailMessage.getFrom(), updateResponse.getTitle(), htmlRenderer.renderResponse(updateResponse));
                    return;
                }
                if (isProductos(command)) {
                    ResponseDTO updateResponse = productoService.update(command.getAttributesValue());
                    smtp.sendEmail(emailMessage.getFrom(), updateResponse.getTitle(), htmlRenderer.renderResponse(updateResponse));
                    return;
                }
                if (isLotes(command)) {
                    ResponseDTO updateResponse = loteService.update(command.getAttributesValue());
                    smtp.sendEmail(emailMessage.getFrom(), updateResponse.getTitle(), htmlRenderer.renderResponse(updateResponse));
                    return;
                }
                if (isInventarios(command)) {
                    ResponseDTO updateResponse = inventarioService.update(command.getAttributesValue());
                    smtp.sendEmail(emailMessage.getFrom(), updateResponse.getTitle(), htmlRenderer.renderResponse(updateResponse));
                    return;
                }
                break;
            case "DELETE":
                if (isClientes(command)) {
                    ResponseDTO deleteResponse = clienteService.delete(command.getAttributesValue());
                    smtp.sendEmail(emailMessage.getFrom(), deleteResponse.getTitle(), htmlRenderer.renderResponse(deleteResponse));
                    return;
                }
                if (isProductos(command)) {
                    ResponseDTO deleteResponse = productoService.delete(command.getAttributesValue());
                    smtp.sendEmail(emailMessage.getFrom(), deleteResponse.getTitle(), htmlRenderer.renderResponse(deleteResponse));
                    return;
                }
                if (isLotes(command)) {
                    ResponseDTO deleteResponse = loteService.delete(command.getAttributesValue());
                    smtp.sendEmail(emailMessage.getFrom(), deleteResponse.getTitle(), htmlRenderer.renderResponse(deleteResponse));
                    return;
                }
                if (isInventarios(command)) {
                    ResponseDTO deleteResponse = inventarioService.delete(command.getAttributesValue());
                    smtp.sendEmail(emailMessage.getFrom(), deleteResponse.getTitle(), htmlRenderer.renderResponse(deleteResponse));
                    return;
                }
                break;
            default:
                break;
        }

        smtp.sendEmail(
                emailMessage.getFrom(),
                "COMANDO_NO_SOPORTADO",
                htmlRenderer.renderError("Comando o entidad fuera de alcance del sistema de inventario.")
        );
    }

    private boolean isClientes(CommandDTO command) {
        return isEntity(command, "clientes");
    }

    private boolean isProductos(CommandDTO command) {
        return isEntity(command, "productos");
    }

    private boolean isLotes(CommandDTO command) {
        return isEntity(command, "lotes");
    }

    private boolean isInventarios(CommandDTO command) {
        return isEntity(command, "inventarios");
    }

    private boolean isEntity(CommandDTO command, String entity) {
        if (command == null || command.getParameters() == null || command.getParameters().length == 0) {
            return false;
        }
        String table = command.getParameters()[0];
        return entity.equalsIgnoreCase(table);
    }

    private boolean hasAttributeSelection(CommandDTO command) {
        return command != null && command.getParameters() != null && command.getParameters().length > 1;
    }
}
