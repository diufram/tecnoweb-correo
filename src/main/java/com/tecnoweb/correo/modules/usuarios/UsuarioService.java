package com.tecnoweb.correo.modules.usuarios;

import com.tecnoweb.correo.shared.core.dto.ResponseDTO;
import com.tecnoweb.correo.shared.infra.db.models.Cliente;
import java.util.List;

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

    public ResponseDTO modificar(Long id, String[][] data) {
        if (id == null) {
            return new ResponseDTO("Modificar usuario", null, "ID invalido para modificar usuario");
        }

        try {
            Cliente cliente = usuarioRepository.findById(id);
            if (cliente == null) {
                return new ResponseDTO("Modificar usuario", null, "Usuario no encontrado");
            }

            String nombres = getValue(data, "nombres");
            String apellidos = getValue(data, "apellidos");
            String nombre = getValue(data, "name");
            if (nombre != null && !nombre.isBlank()) {
                cliente.setName(nombre);
            } else if ((nombres != null && !nombres.isBlank()) || (apellidos != null && !apellidos.isBlank())) {
                String[] actual = splitNombre(cliente.getName());
                String nuevoNombre = nombres != null && !nombres.isBlank() ? nombres : actual[0];
                String nuevoApellido = apellidos != null && !apellidos.isBlank() ? apellidos : actual[1];
                cliente.setName((nuevoNombre + " " + nuevoApellido).trim());
            }

            String email = getValue(data, "email");
            if (email != null && !email.isBlank()) {
                cliente.setEmail(email);
            }

            String nit = firstNotBlank(getValue(data, "nit"), getValue(data, "nit_facturacion"), getValue(data, "ci_nit"));
            if (!nit.isBlank()) {
                cliente.setNitFacturacion(nit);
                cliente.setCiNit(nit);
            }

            String direccion = getValue(data, "direccion");
            if (direccion != null) {
                cliente.setDireccion(direccion);
            }

            String telefono = getValue(data, "telefono");
            if (telefono != null) {
                cliente.setTelefono(telefono);
            }

            String lineaCredito = getValue(data, "linea_credito");
            if (lineaCredito != null && !lineaCredito.isBlank()) {
                cliente.setLineaCredito(parseDoubleOrDefault(lineaCredito, cliente.getLineaCredito()));
            }

            String saldoActual = getValue(data, "saldo_actual");
            if (saldoActual != null && !saldoActual.isBlank()) {
                cliente.setSaldoActual(parseDoubleOrDefault(saldoActual, cliente.getSaldoActual()));
            }

            Cliente updated = usuarioRepository.modificar(id, cliente);
            String[][] response = new String[][]{
                {"ID", "NOMBRE", "EMAIL", "NIT"},
                {String.valueOf(updated.getId()), safe(updated.getName()), safe(updated.getEmail()), safe(updated.getNitFacturacion())}
            };
            return new ResponseDTO("Modificar usuario", response, null);
        } catch (Exception e) {
            return new ResponseDTO("Modificar usuario", null, "Error al modificar usuario: " + e.getMessage());
        }
    }

    public ResponseDTO desactivar(Long id) {
        if (id == null) {
            return new ResponseDTO("Desactivar usuario", null, "ID invalido para desactivar usuario");
        }

        try {
            boolean deactivated = usuarioRepository.desactivar(id);
            if (!deactivated) {
                return new ResponseDTO("Desactivar usuario", null, "Usuario no encontrado");
            }

            String[][] response = new String[][]{
                {"ID", "ESTADO"},
                {String.valueOf(id), "DESACTIVADO"}
            };
            return new ResponseDTO("Desactivar usuario", response, null);
        } catch (Exception e) {
            return new ResponseDTO("Desactivar usuario", null, "Error al desactivar usuario: " + e.getMessage());
        }
    }

    public ResponseDTO listarUsuarios() {
        try {
            List<Cliente> usuarios = usuarioRepository.listarUsuarios();
            String[][] response = new String[usuarios.size() + 1][4];
            response[0] = new String[]{"ID", "NOMBRE", "EMAIL", "NIT"};

            for (int i = 0; i < usuarios.size(); i++) {
                Cliente usuario = usuarios.get(i);
                response[i + 1] = new String[]{
                    String.valueOf(usuario.getId()),
                    safe(usuario.getName()),
                    safe(usuario.getEmail()),
                    safe(usuario.getNitFacturacion())
                };
            }

            return new ResponseDTO("Lista de usuarios", response, null);
        } catch (Exception e) {
            return new ResponseDTO("Lista de usuarios", null, "Error al listar usuarios: " + e.getMessage());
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

    private static String[] splitNombre(String fullName) {
        if (fullName == null || fullName.isBlank()) {
            return new String[]{"", ""};
        }
        String[] parts = fullName.trim().split("\\s+", 2);
        return parts.length == 1 ? new String[]{parts[0], ""} : parts;
    }
}
