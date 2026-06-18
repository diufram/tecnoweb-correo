package com.tecnoweb.correo.modules.productos;

import com.tecnoweb.correo.modules.auditoria.AuditoriaService;
import com.tecnoweb.correo.shared.core.dto.ResponseDTO;
import com.tecnoweb.correo.shared.infra.db.models.Producto;
import com.tecnoweb.correo.shared.infra.email.MailCredentials;
import com.tecnoweb.correo.shared.infra.email.SMTPService;
import java.util.List;

public class ProductoService {

    private final ProductoRepository productoRepository;
    private final AuditoriaService auditoriaService;

    public ProductoService() {
        this.productoRepository = new ProductoRepository();
        this.auditoriaService = new AuditoriaService();
    }

    public void crear(String[][] data, String email, MailCredentials credentials) {
        SMTPService smtpService = new SMTPService(credentials);
        try {
            String nombre = safe(getValue(data, "nombre_comercial"));
            Integer stockActual = parseIntOrDefault(getValue(data, "stock_actual"), 0);

            if (nombre.isBlank()) {
                smtpService.mensaje(email, new ResponseDTO("Crear producto", null, "nombre_comercial es obligatorio"));
                return;
            }

            if (!productoRepository.validarNombre(nombre)) {
                smtpService.mensaje(email, new ResponseDTO("Crear producto", null, "El producto ya existe"));
                return;
            }

            Producto producto = new Producto();
            producto.setNombreComercial(nombre);
            producto.setStockActual(stockActual);

            Producto created = productoRepository.crear(producto);
            auditoriaService.registrarAccion("CREAR_PRODUCTO", resumenProducto(created), email);
            smtpService.mensaje(email, new ResponseDTO("Crear producto", productoToResponse(created), null));
        } catch (Exception e) {
            smtpService.mensaje(email, new ResponseDTO("Crear producto", null, "Error al crear producto: " + e.getMessage()));
        }
    }

    public void modificar(Long id, String[][] data, String email, MailCredentials credentials) {
        SMTPService smtpService = new SMTPService(credentials);
        if (id == null) {
            smtpService.mensaje(email, new ResponseDTO("Modificar producto", null, "ID invalido para modificar producto"));
            return;
        }

        try {
            Producto producto = productoRepository.findById(id);
            if (producto == null) {
                smtpService.mensaje(email, new ResponseDTO("Modificar producto", null, "Producto no encontrado"));
                return;
            }

            String nombre = getValue(data, "nombre_comercial");
            if (nombre != null && !nombre.isBlank() && !nombre.equalsIgnoreCase(producto.getNombreComercial())) {
                if (!productoRepository.validarNombre(nombre, id)) {
                    smtpService.mensaje(email, new ResponseDTO("Modificar producto", null, "El producto ya existe"));
                    return;
                }
                producto.setNombreComercial(nombre);
            }

            String stockActual = getValue(data, "stock_actual");
            if (stockActual != null && !stockActual.isBlank()) {
                producto.setStockActual(parseIntOrDefault(stockActual, producto.getStockActual()));
            }

            Producto updated = productoRepository.modificar(producto);
            auditoriaService.registrarAccion("MODIFICAR_PRODUCTO", resumenProducto(updated), email);
            smtpService.mensaje(email, new ResponseDTO("Modificar producto", productoToResponse(updated), null));
        } catch (Exception e) {
            smtpService.mensaje(email, new ResponseDTO("Modificar producto", null, "Error al modificar producto: " + e.getMessage()));
        }
    }

    public void listarProductos(String email, MailCredentials credentials) {
        SMTPService smtpService = new SMTPService(credentials);
        try {
            List<Producto> productos = productoRepository.listarProductos();
            smtpService.mensaje(email, new ResponseDTO("Lista de productos", productosToResponse(productos), null));
        } catch (Exception e) {
            smtpService.mensaje(email, new ResponseDTO("Lista de productos", null, "Error al listar productos: " + e.getMessage()));
        }
    }

    public void desactivar(Long id, String email, MailCredentials credentials) {
        SMTPService smtpService = new SMTPService(credentials);
        if (id == null) {
            smtpService.mensaje(email, new ResponseDTO("Desactivar producto", null, "ID invalido para desactivar producto"));
            return;
        }

        try {
            Producto producto = productoRepository.findById(id);
            if (producto == null) {
                smtpService.mensaje(email, new ResponseDTO("Desactivar producto", null, "Producto no encontrado"));
                return;
            }

            auditoriaService.registrarAccion("DESACTIVAR_PRODUCTO", resumenProducto(producto), email);
            boolean deactivated = productoRepository.desactivar(id);
            if (!deactivated) {
                smtpService.mensaje(email, new ResponseDTO("Desactivar producto", null, "Producto no encontrado"));
                return;
            }

            smtpService.mensaje(email, new ResponseDTO("Desactivar producto", productoToResponse(producto), null));
        } catch (Exception e) {
            smtpService.mensaje(email, new ResponseDTO("Desactivar producto", null, "Error al desactivar producto: " + e.getMessage()));
        }
    }

    private static String getValue(String[][] data, String key) {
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

    private static Integer parseIntOrDefault(String value, Integer fallback) {
        if (value == null || value.isBlank()) {
            return fallback;
        }
        try {
            return Integer.parseInt(value);
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    private static String safe(String value) {
        return value == null ? "" : value;
    }

    private static String resumenProducto(Producto producto) {
        return "ID: " + producto.getId()
                + ", nombre_comercial: " + safe(producto.getNombreComercial())
                + ", stock_actual: " + producto.getStockActual();
    }

    private static String[][] productoToResponse(Producto producto) {
        return new String[][]{
                {"ID", "NOMBRE_COMERCIAL", "STOCK_ACTUAL"},
                {String.valueOf(producto.getId()), safe(producto.getNombreComercial()), String.valueOf(producto.getStockActual())}
        };
    }

    private static String[][] productosToResponse(List<Producto> productos) {
        String[][] response = new String[productos.size() + 1][3];
        response[0] = new String[]{"ID", "NOMBRE_COMERCIAL", "STOCK_ACTUAL"};
        for (int i = 0; i < productos.size(); i++) {
            Producto producto = productos.get(i);
            response[i + 1] = new String[]{
                    String.valueOf(producto.getId()),
                    safe(producto.getNombreComercial()),
                    String.valueOf(producto.getStockActual())
            };
        }
        return response;
    }
}
