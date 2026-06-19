package com.tecnoweb.correo.modules.productos;

import com.tecnoweb.correo.modules.auditoria.AuditoriaService;
import com.tecnoweb.correo.modules.usuarios.UsuarioRepository;
import com.tecnoweb.correo.shared.core.dto.ResponseDTO;
import com.tecnoweb.correo.shared.infra.db.models.Producto;
import com.tecnoweb.correo.shared.infra.db.models.Usuario;
import java.util.List;

public class ProductoService {

    private final ProductoRepository productoRepository;
    private final AuditoriaService auditoriaService;
    private final UsuarioRepository usuarioRepository;

    public ProductoService() {
        this.productoRepository = new ProductoRepository();
        this.auditoriaService = new AuditoriaService();
        this.usuarioRepository = new UsuarioRepository();
    }

    public ResponseDTO crear(String[][] data, String email) {
        try {
            String nombre = safe(getValue(data, "nombre_comercial"));
            Integer stockActual = parseIntOrDefault(getValue(data, "stock_actual"), 0);

            if (nombre.isBlank()) {
                return new ResponseDTO("Crear producto", null, "nombre_comercial es obligatorio");
            }

            if (!productoRepository.validarNombre(nombre)) {
                return new ResponseDTO("Crear producto", null, "El producto ya existe");
            }

            Producto producto = new Producto();
            producto.setNombreComercial(nombre);
            producto.setStockActual(stockActual);

            Producto created = productoRepository.crear(producto);
            Usuario usuario = usuarioRepository.findByEmail(email);
            auditoriaService.registrarAccion("CREAR_PRODUCTO", resumenProducto(created), usuario);
            return new ResponseDTO("Crear producto", productoToResponse(created), null);
        } catch (Exception e) {
            return new ResponseDTO("Crear producto", null, "Error al crear producto: " + e.getMessage());
        }
    }

    public ResponseDTO modificar(Long id, String[][] data, String email) {
        if (id == null) {
            return new ResponseDTO("Modificar producto", null, "ID invalido para modificar producto");
        }

        try {
            Producto producto = productoRepository.findById(id);
            if (producto == null) {
                return new ResponseDTO("Modificar producto", null, "Producto no encontrado");
            }

            String nombre = getValue(data, "nombre_comercial");
            if (nombre != null && !nombre.isBlank() && !nombre.equalsIgnoreCase(producto.getNombreComercial())) {
                if (!productoRepository.validarNombre(nombre, id)) {
                    return new ResponseDTO("Modificar producto", null, "El producto ya existe");
                }
                producto.setNombreComercial(nombre);
            }

            String stockActual = getValue(data, "stock_actual");
            if (stockActual != null && !stockActual.isBlank()) {
                producto.setStockActual(parseIntOrDefault(stockActual, producto.getStockActual()));
            }

            Producto updated = productoRepository.modificar(producto);
            Usuario usuario = usuarioRepository.findByEmail(email);
            auditoriaService.registrarAccion("MODIFICAR_PRODUCTO", resumenProducto(updated), usuario);
            return new ResponseDTO("Modificar producto", productoToResponse(updated), null);
        } catch (Exception e) {
            return new ResponseDTO("Modificar producto", null, "Error al modificar producto: " + e.getMessage());
        }
    }

    public ResponseDTO listarProductos() {
        try {
            List<Producto> productos = productoRepository.listarProductos();
            return new ResponseDTO("Lista de productos", productosToResponse(productos), null);
        } catch (Exception e) {
            return new ResponseDTO("Lista de productos", null, "Error al listar productos: " + e.getMessage());
        }
    }

    public ResponseDTO desactivar(Long id, String email) {
        if (id == null) {
            return new ResponseDTO("Desactivar producto", null, "ID invalido para desactivar producto");
        }

        try {
            Producto producto = productoRepository.findById(id);
            if (producto == null) {
                return new ResponseDTO("Desactivar producto", null, "Producto no encontrado");
            }

            Usuario usuario = usuarioRepository.findByEmail(email);
            auditoriaService.registrarAccion("DESACTIVAR_PRODUCTO", resumenProducto(producto), usuario);
            boolean deactivated = productoRepository.desactivar(id);
            if (!deactivated) {
                return new ResponseDTO("Desactivar producto", null, "Producto no encontrado");
            }

            return new ResponseDTO("Desactivar producto", productoToResponse(producto), null);
        } catch (Exception e) {
            return new ResponseDTO("Desactivar producto", null, "Error al desactivar producto: " + e.getMessage());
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
