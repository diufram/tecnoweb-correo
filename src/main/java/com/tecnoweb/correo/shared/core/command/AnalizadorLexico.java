package com.tecnoweb.correo.shared.core.command;

import com.tecnoweb.correo.modules.auditoria.AuditoriaController;
import com.tecnoweb.correo.modules.compras.CompraController;
import com.tecnoweb.correo.modules.inventarios.InventarioController;
import com.tecnoweb.correo.modules.productos.ProductoController;
import com.tecnoweb.correo.modules.proveedores.ProveedorController;
import com.tecnoweb.correo.modules.usuarios.UsuarioController;
import com.tecnoweb.correo.modules.ventas.VentaController;
import com.tecnoweb.correo.shared.core.dto.CommandDTO;
import com.tecnoweb.correo.shared.core.dto.ResponseDTO;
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

    public ResponseDTO procesarListarProveedores(String subject, String body) {
        CommandDTO command = encontrarComando(subject, body, this::isListarProveedores);
        return command == null ? null : proveedorController.listarProveedores();
    }

    public ResponseDTO procesarEnviarSolicitudCompra(String subject, String body, String emailPropietario) {
        CommandDTO command = encontrarComando(subject, body, this::isEnviarSolicitudCompra);
        return command == null ? null : compraController.enviarSolicitud(command.getAttributesValue(), emailPropietario);
    }

    public ResponseDTO procesarEnviarContraOferta(String subject, String body, String emailProveedor) {
        CommandDTO command = encontrarComando(subject, body, this::isEnviarContraOferta);
        return command == null ? null : compraController.enviarContraOferta(command.getAttributesValue(), emailProveedor);
    }

    public ResponseDTO procesarAprobarSolicitudCompra(String subject, String body, String emailProveedor) {
        CommandDTO command = encontrarComando(subject, body, this::isAprobarSolicitudCompra);
        return command == null ? null : compraController.aprobarSolicitud(command.getAttributesValue(), emailProveedor);
    }

    public ResponseDTO procesarRechazarSolicitudCompra(String subject, String body, String emailProveedor) {
        CommandDTO command = encontrarComando(subject, body, this::isRechazarSolicitudCompra);
        return command == null ? null : compraController.rechazarSolicitud(command.getAttributesValue(), emailProveedor);
    }

    public ResponseDTO procesarComprasPendientes(String subject, String body, String emailPropietario) {
        CommandDTO command = encontrarComando(subject, body, this::isComprasPendientes);
        return command == null ? null : inventarioController.getComprasPendientes(emailPropietario);
    }

    public ResponseDTO procesarHistorialAuditoria(String subject, String body, String emailPropietario) {
        CommandDTO command = encontrarComando(subject, body, this::isHistorialAuditoria);
        return command == null ? null : auditoriaController.filtrarAuditoria(command.getAttributesValue(), emailPropietario);
    }

    public ResponseDTO procesarPedidoCompra(String subject, String body, String emailCliente) {
        CommandDTO command = encontrarComando(subject, body, this::isPedidoCompra);
        return command == null ? null : ventaController.pedidoCompra(command.getAttributesValue(), emailCliente);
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

    private boolean isHistorialAuditoria(CommandDTO command) {
        return command != null && "LIST".equalsIgnoreCase(command.getCommand()) && isAuditoriaEntity(command);
    }

    private boolean isAuditoriaEntity(CommandDTO command) {
        String[] parameters = command == null ? null : command.getParameters();
        return parameters != null && parameters.length > 0 && "auditoria".equalsIgnoreCase(parameters[0]);
    }

    private boolean isComprasPendientesEntity(CommandDTO command) {
        String[] parameters = command == null ? null : command.getParameters();
        return parameters != null && parameters.length > 0 && "compras_pendientes".equalsIgnoreCase(parameters[0]);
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

    private boolean isProveedores(CommandDTO command) {
        return isEntity(command, "proveedores");
    }

    private boolean isCompras(CommandDTO command) {
        return isEntity(command, "compras");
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
