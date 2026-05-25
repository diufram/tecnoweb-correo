package com.tecnoweb.correo.modules.productos;

import com.tecnoweb.correo.modules.auditoria.AuditoriaService;
import com.tecnoweb.correo.modules.propietario.PropietarioService;
import com.tecnoweb.correo.shared.core.dto.ResponseDTO;
import com.tecnoweb.correo.shared.infra.db.models.Producto;
import com.tecnoweb.correo.shared.infra.db.models.Propietario;
import com.tecnoweb.correo.shared.infra.db.models.User;

import java.util.ArrayList;
import java.util.List;

public class ProductoService {

    private final ProductoRepository repository = new ProductoRepository();
    PropietarioService propietarioService = new PropietarioService();
    private final AuditoriaService auditoriaService = new AuditoriaService();

    public ResponseDTO all() {
        try {
            List<Producto> list = repository.findAll();
            String[][] data = new String[list.size() + 1][3];
            data[0] = new String[]{"ID", "NOMBRE_COMERCIAL", "STOCK_ACTUAL"};
            for (int i = 0; i < list.size(); i++) {
                Producto p = list.get(i);
                data[i + 1] = new String[]{String.valueOf(p.getId()), safe(p.getNombreComercial()), String.valueOf(p.getStockActual())};
            }
            return new ResponseDTO("Lista de Productos", data, null);
        } catch (Exception e) {
            return new ResponseDTO("Lista de Productos", null, "Error al obtener productos: " + e.getMessage());
        }
    }

    public ResponseDTO listAtr(String[] attrs) {
        try {
            List<Producto> list = repository.findAll();
            List<String[]> rows = new ArrayList<>();
            for (Producto p : list) rows.add(mapRow(p, attrs));
            String[][] data = new String[rows.size() + 1][attrs.length];
            for (int i = 0; i < attrs.length; i++) data[0][i] = attrs[i].toUpperCase();
            for (int i = 0; i < rows.size(); i++) data[i + 1] = rows.get(i);
            return new ResponseDTO("Lista de Productos por Atributos", data, null);
        } catch (Exception e) {
            return new ResponseDTO("Lista de Productos por Atributos", null, "Error al obtener productos: " + e.getMessage());
        }
    }

    public ResponseDTO find(String[][] attrsVals) {
        try {
            Long id = parseLong(getValue(attrsVals, "id"));
            if (id == null) return new ResponseDTO("Mostrar producto", null, "ID invalido");
            Producto p = repository.findById(id);
            if (p == null) return new ResponseDTO("Mostrar producto", null, "Producto no encontrado");
            String[][] data = new String[][]{{"ID", "NOMBRE_COMERCIAL", "STOCK_ACTUAL"}, {String.valueOf(p.getId()), safe(p.getNombreComercial()), String.valueOf(p.getStockActual())}};
            return new ResponseDTO("Mostrar producto", data, null);
        } catch (Exception e) {
            return new ResponseDTO("Mostrar producto", null, "Error al buscar producto: " + e.getMessage());
        }
    }

    public Producto findId(Long id){
        try{
            return repository.findById(id);
        }
        catch (Exception ex){
            throw ex;
        }
    }
    public ResponseDTO create1(String[][] attrsVals){
        try {
            Producto p = new Producto();
            p.setNombreComercial(safe(getValue(attrsVals, "nombre_comercial")));
            p.setStockActual(parseIntOrDefault(getValue(attrsVals, "stock_actual"), 0));
            if (p.getNombreComercial().isBlank()) return new ResponseDTO("Crear producto", null, "nombre_comercial es obligatorio");
            Producto created = repository.save(p);
            String[][] data = new String[][]{{"ID", "NOMBRE_COMERCIAL", "STOCK_ACTUAL"}, {String.valueOf(created.getId()), safe(created.getNombreComercial()), String.valueOf(created.getStockActual())}};
            return new ResponseDTO("Crear producto", data, null);
        } catch (Exception e) {
            return new ResponseDTO("Crear producto", null, "Error al crear producto: " + e.getMessage());
        }
    }

    // CU02 Gestión de Productos: CREAR
    // MATIAS FIJATE QUE ENVIE EL USUARIO POR ALGUN TIPO DE LOGIN
    public ResponseDTO create(String[][] attrsVals) {
        try {
            String nombre = safe(getValue(attrsVals, "nombre_comercial"));
            Long propietarioId = Long.parseLong(getValue(attrsVals, "propietario_id"));
            if (nombre.isBlank()) return new ResponseDTO("Crear producto", null, "nombre_comercial es obligatorio");

            if (repository.exiteNombreProducto(nombre)) {
                return new ResponseDTO("Crear producto", null, "El producto ya existe");
            }
            Propietario propietario = propietarioService.findById(propietarioId);
            Producto p = new Producto();
            p.setNombreComercial(nombre);
            p.setStockActual(parseIntOrDefault(getValue(attrsVals, "stock_actual"), 0));

            Producto created = repository.save(p);

            auditoriaService.registrarAccion("CREAR_PRODUCTO", "ID: " + created.getId(), propietario);

            String[][] data = new String[][]{{"ID", "NOMBRE_COMERCIAL", "STOCK_ACTUAL"}, {String.valueOf(created.getId()), safe(created.getNombreComercial()), String.valueOf(created.getStockActual())}};
            return new ResponseDTO("Crear producto", data, null);
        } catch (Exception e) {
            return new ResponseDTO("Crear producto", null, "Error al crear producto: " + e.getMessage());
        }
    }

    // CU02 Gestión de Productos: MODIFICAR //MATIAS FIJATE QUE ENVIE EL USUARIO POR ALGUN TIPO DE LOGIN
    public ResponseDTO update(String[][] attrsVals) {
        try {
            Long id = parseLong(getValue(attrsVals, "id"));
            Long propietarioId = Long.parseLong(getValue(attrsVals, "propietario_id"));
            if (id == null) return new ResponseDTO("Actualizar producto", null, "ID inválido");

            Producto p = repository.findById(id);
            if (p == null) return new ResponseDTO("Actualizar producto", null, "Producto no encontrado");

            Propietario propietario = propietarioService.findById(propietarioId);
            String nuevoNombre = getValue(attrsVals, "nombre_comercial");
            if (nuevoNombre != null && !nuevoNombre.isBlank() && !nuevoNombre.equals(p.getNombreComercial())) {
                if (repository.exiteNombreProducto(nuevoNombre)) {
                    return new ResponseDTO("Actualizar producto", null, "Ya existe otro producto con ese nombre");
                }
                p.setNombreComercial(nuevoNombre);
            }

            String stock = getValue(attrsVals, "stock_actual");
            if (stock != null && !stock.isBlank()) {
                p.setStockActual(parseIntOrDefault(stock, p.getStockActual()));
            }

            Producto updated = repository.save(p);

            auditoriaService.registrarAccion("MODIFICAR_PRODUCTO",
                    "ID: " + updated.getId() + " - Nuevo nombre: " + updated.getNombreComercial(),
                    propietario);

            String[][] data = new String[][]{
                    {"ID", "NOMBRE_COMERCIAL", "STOCK_ACTUAL"},
                    {String.valueOf(updated.getId()), safe(updated.getNombreComercial()), String.valueOf(updated.getStockActual())}
            };
            return new ResponseDTO("Actualizar producto", data, null);

        } catch (Exception e) {
            return new ResponseDTO("Actualizar producto", null, "Error al actualizar: " + e.getMessage());
        }
    }

    public ResponseDTO update1(String[][] attrsVals) {
        try {
            Long id = parseLong(getValue(attrsVals, "id"));
            if (id == null) return new ResponseDTO("Actualizar producto", null, "ID invalido");
            Producto p = repository.findById(id);
            if (p == null) return new ResponseDTO("Actualizar producto", null, "Producto no encontrado");
            String nombre = getValue(attrsVals, "nombre_comercial");
            if (nombre != null && !nombre.isBlank()) p.setNombreComercial(nombre);
            String stock = getValue(attrsVals, "stock_actual");
            if (stock != null && !stock.isBlank()) p.setStockActual(parseIntOrDefault(stock, p.getStockActual()));
            Producto updated = repository.save(p);
            String[][] data = new String[][]{{"ID", "NOMBRE_COMERCIAL", "STOCK_ACTUAL"}, {String.valueOf(updated.getId()), safe(updated.getNombreComercial()), String.valueOf(updated.getStockActual())}};
            return new ResponseDTO("Actualizar producto", data, null);
        } catch (Exception e) {
            return new ResponseDTO("Actualizar producto", null, "Error al actualizar producto: " + e.getMessage());
        }
    }

    public ResponseDTO delete(String[][] attrsVals) {
        try {
            Long id = parseLong(getValue(attrsVals, "id"));
            if (id == null) return new ResponseDTO("Eliminar producto", null, "ID invalido");
            boolean ok = repository.softDelete(id);
            return new ResponseDTO("Eliminar producto", null, ok ? null : "No se pudo eliminar el producto");
        } catch (Exception e) {
            return new ResponseDTO("Eliminar producto", null, "Error al eliminar producto: " + e.getMessage());
        }
    }

    private static String[] mapRow(Producto p, String[] attrs) {
        String[] row = new String[attrs.length];
        for (int i = 0; i < attrs.length; i++) {
            row[i] = switch (attrs[i].toLowerCase()) {
                case "id" -> String.valueOf(p.getId());
                case "nombre_comercial" -> safe(p.getNombreComercial());
                case "stock_actual" -> String.valueOf(p.getStockActual());
                default -> "";
            };
        }
        return row;
    }

    private static String getValue(String[][] attrsVals, String key) {
        if (attrsVals == null) return null;
        for (String[] av : attrsVals) if (av != null && av.length > 1 && key.equalsIgnoreCase(av[0])) return av[1];
        return null;
    }

    private static Integer parseIntOrDefault(String value, Integer def) { try { return value == null || value.isBlank() ? def : Integer.parseInt(value); } catch (Exception e) { return def; } }
    private static Long parseLong(String value) { try { return value == null || value.isBlank() ? null : Long.parseLong(value); } catch (Exception e) { return null; } }
    private static String safe(String v) { return v == null ? "" : v; }
}
