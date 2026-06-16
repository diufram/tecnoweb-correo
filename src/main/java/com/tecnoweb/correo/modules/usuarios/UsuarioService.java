package com.tecnoweb.correo.modules.usuarios;

import com.tecnoweb.correo.shared.core.dto.ResponseDTO;
import com.tecnoweb.correo.shared.infra.db.models.Cliente;

public class UsuarioService {

    private final UsuarioRepository usuarioRepository;

    public UsuarioService() {
        this.usuarioRepository = new UsuarioRepository();
    }

    public ResponseDTO crear(String[][] data) {
        try {
            Cliente cliente = new Cliente();
            String nombres = safe(getValue(data, "nombres"));
            String apellidos = safe(getValue(data, "apellidos"));
            String nombre = safe(getValue(data, "name"));
            String email = safe(getValue(data, "email"));
            String nit = firstNotBlank(getValue(data, "nit"), getValue(data, "nit_facturacion"), getValue(data, "ci_nit"));

            if (nombre.isBlank()) {
                nombre = (nombres + " " + apellidos).trim();
            }
            if (nombre.isBlank() || email.isBlank()) {
                return new ResponseDTO("Crear usuario", null, "Datos invalidos para crear usuario");
            }

            cliente.setName(nombre);
            cliente.setEmail(email);
            cliente.setCiNit(nit.isBlank() ? email : nit);
            cliente.setNitFacturacion(nit);
            cliente.setDireccion(safe(getValue(data, "direccion")));
            cliente.setTelefono(safe(getValue(data, "telefono")));
            cliente.setLineaCredito(parseDoubleOrDefault(getValue(data, "linea_credito"), 0.0));
            cliente.setSaldoActual(parseDoubleOrDefault(getValue(data, "saldo_actual"), 0.0));

            Cliente created = usuarioRepository.create(cliente);
            String[][] response = new String[][]{
                {"ID", "NOMBRE", "EMAIL", "NIT"},
                {String.valueOf(created.getId()), safe(created.getName()), safe(created.getEmail()), safe(created.getNitFacturacion())}
            };
            return new ResponseDTO("Crear usuario", response, null);
        } catch (Exception e) {
            return new ResponseDTO("Crear usuario", null, "Error al crear usuario: " + e.getMessage());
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

    private static String firstNotBlank(String... values) {
        if (values == null) {
            return "";
        }
        for (String value : values) {
            if (value != null && !value.isBlank()) {
                return value;
            }
        }
        return "";
    }

    private static Double parseDoubleOrDefault(String value, Double fallback) {
        if (value == null || value.isBlank()) {
            return fallback;
        }
        try {
            return Double.parseDouble(value);
        } catch (NumberFormatException e) {
            return fallback;
        }
    }

    private static String safe(String value) {
        return value == null ? "" : value;
    }
}
