package com.tecnoweb.correo.shared.core.command;

import com.tecnoweb.correo.modules.productos.ProductoController;
import com.tecnoweb.correo.modules.usuarios.UsuarioController;
import com.tecnoweb.correo.shared.core.dto.CommandDTO;
import com.tecnoweb.correo.shared.core.dto.ResponseDTO;
import java.util.function.Predicate;

public class AnalizadorLexico {

    private final Lexer lexer;
    private final UsuarioController usuarioController;
    private final ProductoController productoController;

    public AnalizadorLexico() {
        this.lexer = new Lexer();
        this.usuarioController = new UsuarioController();
        this.productoController = new ProductoController();
    }

    public CommandDTO sintaxisComando(String texto) {
        return lexer.analizarMensaje(texto);
    }

    public ResponseDTO procesarCrearUsuario(String subject, String body) {
        CommandDTO command = encontrarComando(subject, body, this::isCrearUsuario);
        return command == null ? null : usuarioController.crear(command.getAttributesValue());
    }

    public ResponseDTO procesarModificarUsuario(String subject, String body) {
        CommandDTO command = encontrarComando(subject, body, this::isModificarUsuario);
        return command == null ? null : usuarioController.modificar(getId(command.getAttributesValue()), command.getAttributesValue());
    }

    public ResponseDTO procesarDesactivarUsuario(String subject, String body) {
        CommandDTO command = encontrarComando(subject, body, this::isDesactivarUsuario);
        return command == null ? null : usuarioController.desactivar(getId(command.getAttributesValue()));
    }

    public ResponseDTO procesarListarUsuarios(String subject, String body) {
        CommandDTO command = encontrarComando(subject, body, this::isListarUsuarios);
        return command == null ? null : usuarioController.listarUsuarios();
    }

    public ResponseDTO procesarCrearProducto(String subject, String body, String emailUsuario) {
        CommandDTO command = encontrarComando(subject, body, this::isCrearProducto);
        return command == null ? null : productoController.crear(command.getAttributesValue(), emailUsuario);
    }

    public ResponseDTO procesarModificarProducto(String subject, String body, String emailUsuario) {
        CommandDTO command = encontrarComando(subject, body, this::isModificarProducto);
        return command == null ? null : productoController.modificar(getId(command.getAttributesValue()), command.getAttributesValue(), emailUsuario);
    }

    public ResponseDTO procesarDesactivarProducto(String subject, String body, String emailUsuario) {
        CommandDTO command = encontrarComando(subject, body, this::isDesactivarProducto);
        return command == null ? null : productoController.desactivar(getId(command.getAttributesValue()), emailUsuario);
    }

    public ResponseDTO procesarListarProductos(String subject, String body) {
        CommandDTO command = encontrarComando(subject, body, this::isListarProductos);
        return command == null ? null : productoController.listarProductos();
    }

    private CommandDTO encontrarComando(String subject, String body, Predicate<CommandDTO> matcher) {
        CommandDTO command = sintaxisComando(textoCuerpo(subject));
        if (matcher.test(command)) {
            return command;
        }

        command = sintaxisComando(textoCuerpo(body));
        return matcher.test(command) ? command : null;
    }

    private boolean isUsuarios(CommandDTO command) {
        return isEntity(command, "usuarios");
    }

    private boolean isProductos(CommandDTO command) {
        return isEntity(command, "productos");
    }

    private boolean isEntity(CommandDTO command, String entity) {
        String[] parameters = command == null ? null : command.getParameters();
        return parameters != null && parameters.length > 0 && entity.equalsIgnoreCase(parameters[0]);
    }

    private boolean isCrearUsuario(CommandDTO command) {
        return command != null && "INSERT".equalsIgnoreCase(command.getCommand()) && isUsuarios(command);
    }

    private boolean isModificarUsuario(CommandDTO command) {
        return command != null && "UPDATE".equalsIgnoreCase(command.getCommand()) && isUsuarios(command);
    }

    private boolean isDesactivarUsuario(CommandDTO command) {
        return command != null && "DELETE".equalsIgnoreCase(command.getCommand()) && isUsuarios(command);
    }

    private boolean isListarUsuarios(CommandDTO command) {
        return command != null && "LIST".equalsIgnoreCase(command.getCommand()) && isUsuarios(command);
    }

    private boolean isCrearProducto(CommandDTO command) {
        return command != null && "INSERT".equalsIgnoreCase(command.getCommand()) && isProductos(command);
    }

    private boolean isModificarProducto(CommandDTO command) {
        return command != null && "UPDATE".equalsIgnoreCase(command.getCommand()) && isProductos(command);
    }

    private boolean isDesactivarProducto(CommandDTO command) {
        return command != null && "DELETE".equalsIgnoreCase(command.getCommand()) && isProductos(command);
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

    private String textoCuerpo(String emailTexto) {
        return emailTexto == null ? "" : emailTexto.trim();
    }
}
