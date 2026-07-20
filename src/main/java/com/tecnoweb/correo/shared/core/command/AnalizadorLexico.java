package com.tecnoweb.correo.shared.core.command;

import com.tecnoweb.correo.modules.auditoria.AuditoriaController;
import com.tecnoweb.correo.modules.compras.CompraController;
import com.tecnoweb.correo.modules.inventarios.InventarioController;
import com.tecnoweb.correo.modules.productos.ProductoController;
import com.tecnoweb.correo.modules.proveedores.ProveedorController;
import com.tecnoweb.correo.modules.reportes.ReporteController;
import com.tecnoweb.correo.modules.usuarios.UsuarioController;
import com.tecnoweb.correo.modules.ventas.VentaController;
import com.tecnoweb.correo.modules.pago.PagoController;
import com.tecnoweb.correo.shared.core.dto.CommandDTO;
import com.tecnoweb.correo.shared.core.dto.ResponseDTO;
import com.tecnoweb.correo.shared.infra.db.HibernateUtil;
import com.tecnoweb.correo.shared.infra.email.SMTPService;
import com.tecnoweb.correo.shared.infra.logging.AppLogger;
import jakarta.persistence.EntityManager;

public class AnalizadorLexico {

    private final Lexer lexer;
    private final SMTPService smtpService;
    private final UsuarioController usuarioController;
    private final ProductoController productoController;
    private final ProveedorController proveedorController;
    private final CompraController compraController;
    private final InventarioController inventarioController;
    private final AuditoriaController auditoriaController;
    private final VentaController ventaController;
    private final ReporteController reporteController;
    private final PagoController pagoController;

    public AnalizadorLexico() {
        this.lexer = new Lexer();
        this.smtpService = new SMTPService();
        this.usuarioController = new UsuarioController();
        this.productoController = new ProductoController();
        this.proveedorController = new ProveedorController();
        this.compraController = new CompraController();
        this.inventarioController = new InventarioController();
        this.auditoriaController = new AuditoriaController();
        this.ventaController = new VentaController();
        this.reporteController = new ReporteController();
        this.pagoController = new PagoController();
    }

    public boolean textoCuerpo(String emailTexto) {
        String from = extractEmail(emailTexto);
        String comandoTexto = stripEmail(emailTexto);

        if (!estaRegistrado(from)) {
            AppLogger.warning("POP3", "Mensaje rechazado por remitente no autorizado: " + from);
            smtpService.mensajeNoAutorizado(from);
            return false;
        }

        String texto = textoC(comandoTexto);
        CommandDTO command = sintaxisComando(texto);

        if (command == null || command.getParameters() == null || command.getParameters().length == 0) {
            String normalized = normalizeCommand(texto);
            if ("HELP[];".equalsIgnoreCase(normalized)) {
                smtpService.mensajeHelp(from);
                return true;
            }
            smtpService.mensajeComandoInvalido(from, comandoTexto);
            return true;
        }

        String entity = command.getParameters()[0];
        String accion = command.getCommand();
        ResponseDTO response = null;

        if ("LIST".equalsIgnoreCase(accion) && "proveedor".equalsIgnoreCase(entity)) {
            response = proveedorController.listarProveedores();
        }
        // USUARIO
        else if ("LIST".equalsIgnoreCase(accion) && "usuario".equalsIgnoreCase(entity)) {
            response = usuarioController.listarUsuarios();
        } else if ("INSERT".equalsIgnoreCase(accion) && "usuario".equalsIgnoreCase(entity)) {
            response = usuarioController.crear(command.getAttributesValue());
        } else if ("UPDATE".equalsIgnoreCase(accion) && "usuario".equalsIgnoreCase(entity)) {
            response = usuarioController.modificar(getId(command.getAttributesValue()), command.getAttributesValue());
        } else if ("DELETE".equalsIgnoreCase(accion) && "usuario".equalsIgnoreCase(entity)) {
            response = usuarioController.desactivar(getId(command.getAttributesValue()));
        }
        // PRODUCTO
        else if ("LIST".equalsIgnoreCase(accion) && "producto".equalsIgnoreCase(entity)) {
            response = productoController.listarProductos();
        } else if ("INSERT".equalsIgnoreCase(accion) && "producto".equalsIgnoreCase(entity)) {
            response = productoController.crear(command.getAttributesValue());
        } else if ("UPDATE".equalsIgnoreCase(accion) && "producto".equalsIgnoreCase(entity)) {
            response = productoController.modificar(getId(command.getAttributesValue()), command.getAttributesValue());
        }
        // COMPRA
        else if ("LIST".equalsIgnoreCase(accion) && "compra".equalsIgnoreCase(entity)) {
            response = compraController.listarCompras(command.getAttributesValue());
        } else if ("INSERT".equalsIgnoreCase(accion) && "compra".equalsIgnoreCase(entity)) {
            response = compraController.enviarSolicitud(command.getAttributesValue());
        } else if ("UPDATE".equalsIgnoreCase(accion) && "compra".equalsIgnoreCase(entity)) {
            String estado = getValue(command.getAttributesValue(), "estado");
            if ("CONTRA_OFERTA".equalsIgnoreCase(estado)) {
                response = compraController.enviarContraOferta(command.getAttributesValue());
            } else if ("APROBADO".equalsIgnoreCase(estado)) {
                response = compraController.aprobarSolicitud(command.getAttributesValue());
            } else if ("RECHAZADO".equalsIgnoreCase(estado)) {
                response = compraController.rechazarSolicitud(command.getAttributesValue());
            }
        }
        // INVENTARIO
        else if ("LIST".equalsIgnoreCase(accion) && "compra_pendiente".equalsIgnoreCase(entity)) {
            response = inventarioController.getComprasPendientes();
        }
        // AUDITORIA
        else if ("LIST".equalsIgnoreCase(accion) && "auditoria".equalsIgnoreCase(entity)) {
            response = auditoriaController.filtrarAuditoria(command.getAttributesValue());
        }
        // VENTA
        else if ("LIST".equalsIgnoreCase(accion) && "venta".equalsIgnoreCase(entity)) {
            response = ventaController.listarVentas(command.getAttributesValue());
        }
        else if ("INSERT".equalsIgnoreCase(accion) && "venta".equalsIgnoreCase(entity)) {
            response = ventaController.pedidoCompra(command.getAttributesValue());
        }
        // PAGO DE CUOTA
        else if ("INSERT".equalsIgnoreCase(accion) && "pago".equalsIgnoreCase(entity)) {
            response = pagoController.obtenerMontoCuota(command.getAttributesValue());
        }
        // REPORTE
        else if ("LIST".equalsIgnoreCase(accion) && "reporte".equalsIgnoreCase(entity)) {
            response = reporteController.reporte(command.getAttributesValue());
        }

        if (response == null) {
            smtpService.mensajeComandoInvalido(from, comandoTexto);
            return true;
        }

        smtpService.mensaje(from, response);
        return true;
    }

    public CommandDTO sintaxisComando(String texto) {
        return lexer.analizarMensaje(texto);
    }

    public String textoC(String emailTexto) {
        return emailTexto == null ? "" : emailTexto.trim();
    }

    private String extractEmail(String emailTexto) {
        if (emailTexto == null) {
            return "";
        }
        int newline = emailTexto.indexOf('\n');
        if (newline < 0) {
            return "";
        }
        return emailTexto.substring(0, newline).trim();
    }

    private String stripEmail(String emailTexto) {
        if (emailTexto == null) {
            return "";
        }
        int newline = emailTexto.indexOf('\n');
        if (newline < 0) {
            return "";
        }
        return emailTexto.substring(newline + 1).trim();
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

    private boolean estaRegistrado(String email) {
        String normalizedEmail = normalizeEmail(email);
        if (normalizedEmail.isBlank()) {
            return false;
        }

        EntityManager em = HibernateUtil.getEntityManager();
        try {
            Long count = em.createQuery(
                    "SELECT COUNT(u) FROM Usuario u WHERE LOWER(u.email) = LOWER(:email)",
                    Long.class).setParameter("email", normalizedEmail).getSingleResult();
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
