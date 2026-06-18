package com.tecnoweb.correo.shared.core.command;

import com.tecnoweb.correo.modules.auditoria.AuditoriaController;
import com.tecnoweb.correo.modules.compras.CompraController;
import com.tecnoweb.correo.modules.inventarios.InventarioController;
import com.tecnoweb.correo.modules.productos.ProductoController;
import com.tecnoweb.correo.modules.proveedores.ProveedorController;
import com.tecnoweb.correo.modules.usuarios.UsuarioController;
import com.tecnoweb.correo.modules.ventas.VentaController;
import com.tecnoweb.correo.shared.core.dto.CommandDTO;
import com.tecnoweb.correo.shared.infra.db.HibernateUtil;
import com.tecnoweb.correo.shared.infra.email.MailCredentials;
import com.tecnoweb.correo.shared.infra.email.SMTPService;
import jakarta.persistence.EntityManager;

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

    public void procesar(String emailTexto, String email, MailCredentials credentials) {
        SMTPService smtpService = new SMTPService(credentials);

        if (!isRegisteredSender(email)) {
            smtpService.mensajeErrorTexto(
                    email,
                    "Correo no autorizado. El remitente no esta registrado en el sistema."
            );
            return;
        }

        String texto = textoCuerpo(emailTexto);
        CommandDTO command = sintaxisComando(texto);

        if (command == null || command.getParameters() == null || command.getParameters().length == 0) {
            String normalized = normalizeCommand(texto);
            if ("START[];".equalsIgnoreCase(normalized)) {
                smtpService.mensajeStart(email);
                return;
            }
            if ("HELP[];".equalsIgnoreCase(normalized)) {
                smtpService.mensajeHelp(email);
                return;
            }
            smtpService.mensajeComandoInvalido(email, emailTexto);
            return;
        }

        String entity = command.getParameters()[0];
        String accion = command.getCommand();

        if ("LIST".equalsIgnoreCase(accion) && "proveedor".equalsIgnoreCase(entity)) {
            proveedorController.listarProveedores(email, credentials);
            return;
        }
        if ("LIST".equalsIgnoreCase(accion) && "compra_pendiente".equalsIgnoreCase(entity)) {
            inventarioController.getComprasPendientes(email, credentials);
            return;
        }
        if ("LIST".equalsIgnoreCase(accion) && "auditoria".equalsIgnoreCase(entity)) {
            auditoriaController.filtrarAuditoria(command.getAttributesValue(), email, credentials);
            return;
        }
        if ("LIST".equalsIgnoreCase(accion) && "usuario".equalsIgnoreCase(entity)) {
            usuarioController.listarUsuarios(email, credentials);
            return;
        }
        if ("LIST".equalsIgnoreCase(accion) && "producto".equalsIgnoreCase(entity)) {
            productoController.listarProductos(email, credentials);
            return;
        }

        if ("INSERT".equalsIgnoreCase(accion) && "usuario".equalsIgnoreCase(entity)) {
            usuarioController.crear(command.getAttributesValue(), email, credentials);
            return;
        }
        if ("UPDATE".equalsIgnoreCase(accion) && "usuario".equalsIgnoreCase(entity)) {
            usuarioController.modificar(getId(command.getAttributesValue()), command.getAttributesValue(), email, credentials);
            return;
        }
        if ("DELETE".equalsIgnoreCase(accion) && "usuario".equalsIgnoreCase(entity)) {
            usuarioController.desactivar(getId(command.getAttributesValue()), email, credentials);
            return;
        }

        if ("INSERT".equalsIgnoreCase(accion) && "producto".equalsIgnoreCase(entity)) {
            productoController.crear(command.getAttributesValue(), email, credentials);
            return;
        }
        if ("UPDATE".equalsIgnoreCase(accion) && "producto".equalsIgnoreCase(entity)) {
            productoController.modificar(getId(command.getAttributesValue()), command.getAttributesValue(), email, credentials);
            return;
        }
        if ("DELETE".equalsIgnoreCase(accion) && "producto".equalsIgnoreCase(entity)) {
            productoController.desactivar(getId(command.getAttributesValue()), email, credentials);
            return;
        }

        if ("INSERT".equalsIgnoreCase(accion) && "compra".equalsIgnoreCase(entity)) {
            compraController.enviarSolicitud(command.getAttributesValue(), email, credentials);
            return;
        }
        if ("UPDATE".equalsIgnoreCase(accion) && "compra".equalsIgnoreCase(entity)) {
            String estado = getValue(command.getAttributesValue(), "estado");
            if ("CONTRA_OFERTA".equalsIgnoreCase(estado)) {
                compraController.enviarContraOferta(command.getAttributesValue(), email, credentials);
            } else if ("APROBADO".equalsIgnoreCase(estado)) {
                compraController.aprobarSolicitud(command.getAttributesValue(), email, credentials);
            } else if ("RECHAZADO".equalsIgnoreCase(estado)) {
                compraController.rechazarSolicitud(command.getAttributesValue(), email, credentials);
            } else {
                smtpService.mensajeComandoInvalido(email, emailTexto);
            }
            return;
        }

        if ("INSERT".equalsIgnoreCase(accion) && "venta".equalsIgnoreCase(entity)) {
            ventaController.pedidoCompra(command.getAttributesValue(), email, credentials);
            return;
        }

        smtpService.mensajeComandoInvalido(email, emailTexto);
    }

    public CommandDTO sintaxisComando(String texto) {
        return lexer.analizarMensaje(texto);
    }

    public String textoCuerpo(String emailTexto) {
        return emailTexto == null ? "" : emailTexto.trim();
    }

    private String normalizeCommand(String commandText) {
        String normalized = commandText == null ? "" : commandText.trim();
        return normalized.endsWith(";") ? normalized : normalized + ";";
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

    private boolean isRegisteredSender(String email) {
        String normalizedEmail = normalizeEmail(email);
        if (normalizedEmail.isBlank()) {
            return false;
        }

        EntityManager em = HibernateUtil.getEntityManager();
        try {
            Long count = em.createQuery(
                    "SELECT COUNT(u) FROM User u WHERE LOWER(u.email) = LOWER(:email)",
                    Long.class
            ).setParameter("email", normalizedEmail).getSingleResult();
            return count > 0;
        } finally {
            em.close();
        }
    }

    private String normalizeEmail(String email) {
        if (email == null) {
            return "";
        }

        String value = email.trim();
        int start = value.indexOf('<');
        int end = value.indexOf('>');
        if (start >= 0 && end > start) {
            value = value.substring(start + 1, end).trim();
        }
        return value.toLowerCase();
    }
}
