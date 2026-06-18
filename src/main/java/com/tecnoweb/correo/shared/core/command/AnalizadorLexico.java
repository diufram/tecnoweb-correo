package com.tecnoweb.correo.shared.core.command;

import com.tecnoweb.correo.modules.auditoria.AuditoriaController;
import com.tecnoweb.correo.modules.compras.CompraController;
import com.tecnoweb.correo.modules.inventarios.InventarioController;
import com.tecnoweb.correo.modules.productos.ProductoController;
import com.tecnoweb.correo.modules.proveedores.ProveedorController;
import com.tecnoweb.correo.modules.usuarios.UsuarioController;
import com.tecnoweb.correo.modules.ventas.VentaController;
import com.tecnoweb.correo.shared.core.dto.CommandDTO;
import com.tecnoweb.correo.shared.infra.email.MailCredentials;
import java.util.function.Predicate;

public class AnalizadorLexico {

    private final Lexer lexer;
    private final UsuarioController usuarioController;
    private final ProductoController productoController;
    private final ProveedorController proveedorController;
    private final CompraController compraController;
    private final InventarioController inventarioController;
    private final AuditoriaController auditoriaController;
    private final VentaController ventaController;

    public AnalizadorLexico() {
        this.lexer = new Lexer();
        this.usuarioController = new UsuarioController();
        this.productoController = new ProductoController();
        this.proveedorController = new ProveedorController();
        this.compraController = new CompraController();
        this.inventarioController = new InventarioController();
        this.auditoriaController = new AuditoriaController();
        this.ventaController = new VentaController();
    }

    public CommandDTO sintaxisComando(String texto) {
        return lexer.analizarMensaje(texto);
    }

    public boolean procesarCrearUsuario(String subject, String body, String email, MailCredentials credentials) {
        CommandDTO command = encontrarComando(subject, body, this::isCrearUsuario);
        if (command == null) {
            return false;
        }
        usuarioController.crear(command.getAttributesValue(), email, credentials);
        return true;
    }

    public boolean procesarModificarUsuario(String subject, String body, String email, MailCredentials credentials) {
        CommandDTO command = encontrarComando(subject, body, this::isModificarUsuario);
        if (command == null) {
            return false;
        }
        usuarioController.modificar(getId(command.getAttributesValue()), command.getAttributesValue(), email, credentials);
        return true;
    }

    public boolean procesarDesactivarUsuario(String subject, String body, String email, MailCredentials credentials) {
        CommandDTO command = encontrarComando(subject, body, this::isDesactivarUsuario);
        if (command == null) {
            return false;
        }
        usuarioController.desactivar(getId(command.getAttributesValue()), email, credentials);
        return true;
    }

    public boolean procesarListarUsuarios(String subject, String body, String email, MailCredentials credentials) {
        CommandDTO command = encontrarComando(subject, body, this::isListarUsuarios);
        if (command == null) {
            return false;
        }
        usuarioController.listarUsuarios(email, credentials);
        return true;
    }

    public boolean procesarCrearProducto(String subject, String body, String email, MailCredentials credentials) {
        CommandDTO command = encontrarComando(subject, body, this::isCrearProducto);
        if (command == null) {
            return false;
        }
        productoController.crear(command.getAttributesValue(), email, credentials);
        return true;
    }

    public boolean procesarModificarProducto(String subject, String body, String email, MailCredentials credentials) {
        CommandDTO command = encontrarComando(subject, body, this::isModificarProducto);
        if (command == null) {
            return false;
        }
        productoController.modificar(getId(command.getAttributesValue()), command.getAttributesValue(), email, credentials);
        return true;
    }

    public boolean procesarDesactivarProducto(String subject, String body, String email, MailCredentials credentials) {
        CommandDTO command = encontrarComando(subject, body, this::isDesactivarProducto);
        if (command == null) {
            return false;
        }
        productoController.desactivar(getId(command.getAttributesValue()), email, credentials);
        return true;
    }

    public boolean procesarListarProductos(String subject, String body, String email, MailCredentials credentials) {
        CommandDTO command = encontrarComando(subject, body, this::isListarProductos);
        if (command == null) {
            return false;
        }
        productoController.listarProductos(email, credentials);
        return true;
    }

    public boolean procesarListarProveedores(String subject, String body, String email, MailCredentials credentials) {
        CommandDTO command = encontrarComando(subject, body, this::isListarProveedores);
        if (command == null) {
            return false;
        }
        proveedorController.listarProveedores(email, credentials);
        return true;
    }

    public boolean procesarEnviarSolicitudCompra(String subject, String body, String email, MailCredentials credentials) {
        CommandDTO command = encontrarComando(subject, body, this::isEnviarSolicitudCompra);
        if (command == null) {
            return false;
        }
        compraController.enviarSolicitud(command.getAttributesValue(), email, credentials);
        return true;
    }

    public boolean procesarEnviarContraOferta(String subject, String body, String email, MailCredentials credentials) {
        CommandDTO command = encontrarComando(subject, body, this::isEnviarContraOferta);
        if (command == null) {
            return false;
        }
        compraController.enviarContraOferta(command.getAttributesValue(), email, credentials);
        return true;
    }

    public boolean procesarAprobarSolicitudCompra(String subject, String body, String email, MailCredentials credentials) {
        CommandDTO command = encontrarComando(subject, body, this::isAprobarSolicitudCompra);
        if (command == null) {
            return false;
        }
        compraController.aprobarSolicitud(command.getAttributesValue(), email, credentials);
        return true;
    }

    public boolean procesarRechazarSolicitudCompra(String subject, String body, String email, MailCredentials credentials) {
        CommandDTO command = encontrarComando(subject, body, this::isRechazarSolicitudCompra);
        if (command == null) {
            return false;
        }
        compraController.rechazarSolicitud(command.getAttributesValue(), email, credentials);
        return true;
    }

    public boolean procesarComprasPendientes(String subject, String body, String email, MailCredentials credentials) {
        CommandDTO command = encontrarComando(subject, body, this::isComprasPendientes);
        if (command == null) {
            return false;
        }
        inventarioController.getComprasPendientes(email, credentials);
        return true;
    }

    public boolean procesarHistorialAuditoria(String subject, String body, String email, MailCredentials credentials) {
        CommandDTO command = encontrarComando(subject, body, this::isHistorialAuditoria);
        if (command == null) {
            return false;
        }
        auditoriaController.filtrarAuditoria(command.getAttributesValue(), email, credentials);
        return true;
    }

    public boolean procesarPedidoCompra(String subject, String body, String email, MailCredentials credentials) {
        CommandDTO command = encontrarComando(subject, body, this::isPedidoCompra);
        if (command == null) {
            return false;
        }
        ventaController.pedidoCompra(command.getAttributesValue(), email, credentials);
        return true;
    }

    private boolean isHistorialAuditoria(CommandDTO command) {
        return command != null && "LIST".equalsIgnoreCase(command.getCommand()) && isAuditoriaEntity(command);
    }

    private boolean isPedidoCompra(CommandDTO command) {
        return command != null && "INSERT".equalsIgnoreCase(command.getCommand()) && isVentaEntity(command);
    }

    private boolean isAuditoriaEntity(CommandDTO command) {
        String[] parameters = command == null ? null : command.getParameters();
        return parameters != null && parameters.length > 0 && "auditoria".equalsIgnoreCase(parameters[0]);
    }

    private boolean isVentaEntity(CommandDTO command) {
        String[] parameters = command == null ? null : command.getParameters();
        return parameters != null && parameters.length > 0 && "venta".equalsIgnoreCase(parameters[0]);
    }

    private boolean isComprasPendientes(CommandDTO command) {
        return command != null && "LIST".equalsIgnoreCase(command.getCommand()) && isComprasPendientesEntity(command);
    }

    private boolean isComprasPendientesEntity(CommandDTO command) {
        String[] parameters = command == null ? null : command.getParameters();
        return parameters != null && parameters.length > 0 && "compra_pendiente".equalsIgnoreCase(parameters[0]);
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
        return isEntity(command, "usuario");
    }

    private boolean isProductos(CommandDTO command) {
        return isEntity(command, "producto");
    }

    private boolean isProveedores(CommandDTO command) {
        return isEntity(command, "proveedor");
    }

    private boolean isCompras(CommandDTO command) {
        return isEntity(command, "compra");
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

    private boolean isListarProveedores(CommandDTO command) {
        return command != null && "LIST".equalsIgnoreCase(command.getCommand()) && isProveedores(command);
    }

    private boolean isEnviarSolicitudCompra(CommandDTO command) {
        return command != null && "INSERT".equalsIgnoreCase(command.getCommand()) && isCompras(command);
    }

    private boolean isEnviarContraOferta(CommandDTO command) {
        return command != null
                && "UPDATE".equalsIgnoreCase(command.getCommand())
                && isCompras(command)
                && "CONTRA_OFERTA".equalsIgnoreCase(getValue(command.getAttributesValue(), "estado"));
    }

    private boolean isAprobarSolicitudCompra(CommandDTO command) {
        return command != null
                && "UPDATE".equalsIgnoreCase(command.getCommand())
                && isCompras(command)
                && "APROBADO".equalsIgnoreCase(getValue(command.getAttributesValue(), "estado"));
    }

    private boolean isRechazarSolicitudCompra(CommandDTO command) {
        return command != null
                && "UPDATE".equalsIgnoreCase(command.getCommand())
                && isCompras(command)
                && "RECHAZADO".equalsIgnoreCase(getValue(command.getAttributesValue(), "estado"));
    }

    private String getValue(String[][] data, String key) {
        if (data == null) {
            return null;
        }
        for (String[] pair : data) {
            if (pair != null && pair.length >= 2 && key.equalsIgnoreCase(pair[0])) {
                return pair[1];
            }
        }
        return null;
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
