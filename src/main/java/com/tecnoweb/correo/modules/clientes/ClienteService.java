package com.tecnoweb.correo.modules.clientes;

import com.tecnoweb.correo.shared.core.dto.ResponseDTO;
import com.tecnoweb.correo.shared.infra.db.models.Cliente;
import java.util.ArrayList;
import java.util.List;

public class ClienteService {

    private final ClienteRepository clienteRepository;

    public ClienteService() {
        this.clienteRepository = new ClienteRepository();
    }

    public ResponseDTO all() {
        try {
            List<Cliente> clientes = clienteRepository.findAll();
            String[][] data = new String[clientes.size() + 1][5];
            data[0] = new String[]{"ID", "NOMBRES", "APELLIDOS", "EMAIL", "NIT"};

            for (int i = 0; i < clientes.size(); i++) {
                Cliente c = clientes.get(i);
                String[] nombres = splitNombre(c.getName());
                data[i + 1][0] = String.valueOf(c.getId());
                data[i + 1][1] = nombres[0];
                data[i + 1][2] = nombres[1];
                data[i + 1][3] = c.getEmail();
                data[i + 1][4] = c.getNitFacturacion();
            }

            return new ResponseDTO("Lista de Clientes", data, null);
        } catch (Exception e) {
            return new ResponseDTO("Lista de Clientes", null, "Error al obtener los clientes: " + e.getMessage());
        }
    }

    public ResponseDTO listAtr(String[] atributos, String atrs) {
        try {
            List<Cliente> clientes = clienteRepository.findAll();
            List<String[]> rows = new ArrayList<>();
            for (Cliente c : clientes) {
                rows.add(buildRow(c, atributos));
            }

            String[][] data = new String[rows.size() + 1][atributos.length];
            for (int i = 0; i < atributos.length; i++) {
                data[0][i] = atributos[i].toUpperCase();
            }
            for (int i = 0; i < rows.size(); i++) {
                data[i + 1] = rows.get(i);
            }

            return new ResponseDTO("Lista de Clientes por Atributos", data, null);
        } catch (Exception e) {
            return new ResponseDTO("Lista de Clientes por Atributos", null, "Error al obtener clientes: " + e.getMessage());
        }
    }

    public ResponseDTO find(String[][] atributosValor) {
        String id = getValue(atributosValor, "id");
        if (id == null || id.isBlank()) {
            return new ResponseDTO("Mostrar cliente", null, "ID inválido para búsqueda");
        }

        try {
            Cliente cliente = clienteRepository.findById(Long.parseLong(id));
            if (cliente == null) {
                return new ResponseDTO("Mostrar cliente", null, "Cliente no encontrado");
            }

            String[] nombres = splitNombre(cliente.getName());
            String[][] data = new String[][]{
                {"ID", "NOMBRES", "APELLIDOS", "EMAIL", "NIT"},
                {String.valueOf(cliente.getId()), nombres[0], nombres[1], safe(cliente.getEmail()), safe(cliente.getNitFacturacion())}
            };

            return new ResponseDTO("Mostrar cliente", data, null);
        } catch (Exception e) {
            return new ResponseDTO("Mostrar cliente", null, "Error al buscar cliente: " + e.getMessage());
        }
    }

    public ResponseDTO create(String[][] atributosValor) {
        try {
            Cliente cliente = new Cliente();
            String nombres = safe(getValue(atributosValor, "nombres"));
            String apellidos = safe(getValue(atributosValor, "apellidos"));
            String email = safe(getValue(atributosValor, "email"));
            String nit = safe(getValue(atributosValor, "nit"));

            if (nombres.isBlank() || apellidos.isBlank() || email.isBlank()) {
                return new ResponseDTO("Crear cliente", null, "Datos inválidos para crear cliente");
            }

            cliente.setName((nombres + " " + apellidos).trim());
            cliente.setEmail(email);
            cliente.setNitFacturacion(nit);
            cliente.setCiNit(nit.isBlank() ? email : nit);
            cliente.setDireccion(safe(getValue(atributosValor, "direccion")));
            cliente.setTelefono(safe(getValue(atributosValor, "telefono")));
            cliente.setLineaCredito(parseDoubleOrDefault(getValue(atributosValor, "linea_credito"), 0.0));
            cliente.setSaldoActual(parseDoubleOrDefault(getValue(atributosValor, "saldo_actual"), 0.0));

            Cliente created = clienteRepository.save(cliente);
            String[] split = splitNombre(created.getName());
            String[][] data = new String[][]{
                {"ID", "NOMBRES", "APELLIDOS", "EMAIL", "NIT"},
                {String.valueOf(created.getId()), split[0], split[1], safe(created.getEmail()), safe(created.getNitFacturacion())}
            };
            return new ResponseDTO("Crear cliente", data, null);
        } catch (Exception e) {
            return new ResponseDTO("Crear cliente", null, "Error al crear cliente: " + e.getMessage());
        }
    }

    public ResponseDTO update(String[][] atributosValor) {
        String id = getValue(atributosValor, "id");
        if (id == null || id.isBlank()) {
            return new ResponseDTO("Actualizar cliente", null, "Error de validación para actualización");
        }

        try {
            Cliente cliente = clienteRepository.findById(Long.parseLong(id));
            if (cliente == null) {
                return new ResponseDTO("Actualizar cliente", null, "Cliente no encontrado");
            }

            String nombres = getValue(atributosValor, "nombres");
            String apellidos = getValue(atributosValor, "apellidos");
            if ((nombres != null && !nombres.isBlank()) || (apellidos != null && !apellidos.isBlank())) {
                String[] current = splitNombre(cliente.getName());
                String n = (nombres != null && !nombres.isBlank()) ? nombres : current[0];
                String a = (apellidos != null && !apellidos.isBlank()) ? apellidos : current[1];
                cliente.setName((n + " " + a).trim());
            }

            String email = getValue(atributosValor, "email");
            if (email != null && !email.isBlank()) {
                cliente.setEmail(email);
            }

            String nit = getValue(atributosValor, "nit");
            if (nit != null && !nit.isBlank()) {
                cliente.setNitFacturacion(nit);
                cliente.setCiNit(nit);
            }

            Cliente updated = clienteRepository.save(cliente);
            String[] split = splitNombre(updated.getName());
            String[][] data = new String[][]{
                {"ID", "NOMBRES", "APELLIDOS", "EMAIL", "NIT"},
                {String.valueOf(updated.getId()), split[0], split[1], safe(updated.getEmail()), safe(updated.getNitFacturacion())}
            };
            return new ResponseDTO("Actualizar cliente", data, null);
        } catch (Exception e) {
            return new ResponseDTO("Actualizar cliente", null, "Error al actualizar cliente: " + e.getMessage());
        }
    }

    public ResponseDTO delete(String[][] atributosValor) {
        String id = getValue(atributosValor, "id");
        if (id == null || id.isBlank()) {
            return new ResponseDTO("Eliminar cliente", null, "ID inválido para eliminación");
        }

        try {
            boolean deleted = clienteRepository.softDelete(Long.parseLong(id));
            if (!deleted) {
                return new ResponseDTO("Eliminar cliente", null, "No se pudo eliminar el cliente");
            }
            return new ResponseDTO("Eliminar cliente", null, null);
        } catch (Exception e) {
            return new ResponseDTO("Eliminar cliente", null, "Error al eliminar cliente: " + e.getMessage());
        }
    }

    private static String getValue(String[][] atributosValor, String attr) {
        if (atributosValor == null) {
            return null;
        }
        for (String[] pair : atributosValor) {
            if (pair != null && pair.length >= 2 && attr.equalsIgnoreCase(pair[0])) {
                return pair[1];
            }
        }
        return null;
    }

    private static String safe(String value) {
        return value == null ? "" : value;
    }

    private static Double parseDoubleOrDefault(String value, Double def) {
        if (value == null || value.isBlank()) {
            return def;
        }
        try {
            return Double.parseDouble(value);
        } catch (NumberFormatException e) {
            return def;
        }
    }

    private static String[] splitNombre(String fullName) {
        if (fullName == null || fullName.isBlank()) {
            return new String[]{"", ""};
        }
        String[] parts = fullName.trim().split("\\s+", 2);
        if (parts.length == 1) {
            return new String[]{parts[0], ""};
        }
        return parts;
    }

    private static String[] buildRow(Cliente c, String[] atributos) {
        String[] row = new String[atributos.length];
        String[] split = splitNombre(c.getName());
        for (int i = 0; i < atributos.length; i++) {
            String a = atributos[i].toLowerCase();
            row[i] = switch (a) {
                case "id" -> String.valueOf(c.getId());
                case "nombres" -> split[0];
                case "apellidos" -> split[1];
                case "email" -> safe(c.getEmail());
                case "nit" -> safe(c.getNitFacturacion());
                case "linea_credito" -> String.valueOf(c.getLineaCredito());
                case "saldo_actual" -> String.valueOf(c.getSaldoActual());
                default -> "";
            };
        }
        return row;
    }
}
