package com.tecnoweb.correo.modules.usuarios;

import com.tecnoweb.correo.modules.auditoria.AuditoriaService;
import com.tecnoweb.correo.shared.core.dto.ResponseDTO;
import com.tecnoweb.correo.shared.infra.db.models.Cliente;
import com.tecnoweb.correo.shared.infra.db.models.Propietario;
import com.tecnoweb.correo.shared.infra.db.models.Proveedor;
import com.tecnoweb.correo.shared.infra.db.models.Usuario;
import java.util.List;

public class UsuarioService {

    private final UsuarioRepository usuarioRepository;
    private final AuditoriaService auditoriaService;

    public UsuarioService() {
        this.usuarioRepository = new UsuarioRepository();
        this.auditoriaService = new AuditoriaService();
    }

    public ResponseDTO crear(String[][] data) {
        try {
            Cliente cliente = new Cliente();
            String nombres = safe(getValue(data, "nombres"));
            String apellidos = safe(getValue(data, "apellidos"));
            String nombre = safe(getValue(data, "nombre"));
            String emailCliente = safe(getValue(data, "email"));
            String nit = firstNotBlank(getValue(data, "nit"), getValue(data, "nit_facturacion"), getValue(data, "ci_nit"));

            if (nombre.isBlank()) {
                nombre = (nombres + " " + apellidos).trim();
            }
            if (nombre.isBlank() || emailCliente.isBlank()) {
                return new ResponseDTO("Crear usuario", null, "Datos invalidos para crear usuario");
            }

            cliente.setName(nombre);
            cliente.setEmail(emailCliente);
            cliente.setCiNit(nit.isBlank() ? emailCliente : nit);
            cliente.setNitFacturacion(nit);
            cliente.setDireccion(safe(getValue(data, "direccion")));
            cliente.setTelefono(safe(getValue(data, "telefono")));
            cliente.setLineaCredito(parseDoubleOrDefault(getValue(data, "linea_credito"), 0.0));
            cliente.setSaldoActual(parseDoubleOrDefault(getValue(data, "saldo_actual"), 0.0));

            Cliente created = usuarioRepository.create(cliente);
            Usuario usuario = usuarioRepository.findByEmail(emailCliente);
            auditoriaService.registrarAccion("CREAR_USUARIO", resumenUsuario(created), usuario);
            return new ResponseDTO("Crear usuario", usuarioToResponse(created), null);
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
            String nombre = getValue(data, "nombre");
            if (nombre != null && !nombre.isBlank()) {
                cliente.setName(nombre);
            } else if ((nombres != null && !nombres.isBlank()) || (apellidos != null && !apellidos.isBlank())) {
                String[] actual = splitNombre(cliente.getName());
                String nuevoNombre = nombres != null && !nombres.isBlank() ? nombres : actual[0];
                String nuevoApellido = apellidos != null && !apellidos.isBlank() ? apellidos : actual[1];
                cliente.setName((nuevoNombre + " " + nuevoApellido).trim());
            }

            String emailCliente = getValue(data, "email");
            if (emailCliente != null && !emailCliente.isBlank()) {
                cliente.setEmail(emailCliente);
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
            Usuario usuario = usuarioRepository.findByIdAsUsuario(id);
            auditoriaService.registrarAccion("MODIFICAR_USUARIO", resumenUsuario(updated), usuario);
            return new ResponseDTO("Modificar usuario", usuarioToResponse(updated), null);
        } catch (Exception e) {
            return new ResponseDTO("Modificar usuario", null, "Error al modificar usuario: " + e.getMessage());
        }
    }

    public ResponseDTO desactivar(Long id) {
        if (id == null) {
            return new ResponseDTO("Desactivar usuario", null, "ID invalido para desactivar usuario");
        }

        try {
            Cliente cliente = usuarioRepository.findById(id);
            if (cliente == null) {
                return new ResponseDTO("Desactivar usuario", null, "Usuario no encontrado");
            }

            Usuario usuario = usuarioRepository.findByIdAsUsuario(id);
            auditoriaService.registrarAccion("DESACTIVAR_USUARIO", resumenUsuario(cliente), usuario);
            boolean deactivated = usuarioRepository.desactivar(id);
            if (!deactivated) {
                return new ResponseDTO("Desactivar usuario", null, "Usuario no encontrado");
            }

            return new ResponseDTO("Desactivar usuario", usuarioToResponse(cliente), null);
        } catch (Exception e) {
            return new ResponseDTO("Desactivar usuario", null, "Error al desactivar usuario: " + e.getMessage());
        }
    }

    public ResponseDTO listarUsuarios() {
        try {
            List<Usuario> usuarios = usuarioRepository.listarUsuarios();
            return new ResponseDTO("Lista de usuarios", usuariosToResponse(usuarios), null);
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

    private static String resumenUsuario(Cliente usuario) {
        return "ID: " + usuario.getId()
                + ", nombre: " + safe(usuario.getName())
                + ", email: " + safe(usuario.getEmail())
                + ", nit: " + safe(usuario.getNitFacturacion());
    }

    private static String[][] usuarioToResponse(Cliente usuario) {
        return new String[][]{
                {
                        "ID",
                        "CI_NIT",
                        "NOMBRE",
                        "EMAIL",
                        "DIRECCION",
                        "TELEFONO",
                        "LINEA_CREDITO",
                        "NIT_FACTURACION",
                        "SALDO_ACTUAL",
                        "TIPO"
                },
                {
                        String.valueOf(usuario.getId()),
                        safe(usuario.getCiNit()),
                        safe(usuario.getName()),
                        safe(usuario.getEmail()),
                        safe(usuario.getDireccion()),
                        safe(usuario.getTelefono()),
                        String.valueOf(usuario.getLineaCredito()),
                        safe(usuario.getNitFacturacion()),
                        String.valueOf(usuario.getSaldoActual()),
                        "CLIENTE"
                }
        };
    }

    private static String[][] usuariosToResponse(List<Usuario> usuarios) {
        String[][] response = new String[usuarios.size() + 1][11];
        response[0] = new String[]{
                "ID",
                "CI_NIT",
                "NOMBRE",
                "EMAIL",
                "DIRECCION",
                "TELEFONO",
                "LINEA_CREDITO",
                "NIT_FACTURACION",
                "SALDO_ACTUAL",
                "EMPRESA",
                "TIPO"
        };

        for (int i = 0; i < usuarios.size(); i++) {
            Usuario usuario = usuarios.get(i);
            Cliente cliente = usuario instanceof Cliente ? (Cliente) usuario : null;
            Proveedor proveedor = usuario instanceof Proveedor ? (Proveedor) usuario : null;
            Propietario propietario = usuario instanceof Propietario ? (Propietario) usuario : null;
            response[i + 1] = new String[]{
                    String.valueOf(usuario.getId()),
                    safe(usuario.getCiNit()),
                    safe(usuario.getName()),
                    safe(usuario.getEmail()),
                    safe(usuario.getDireccion()),
                    safe(usuario.getTelefono()),
                    cliente == null ? "" : String.valueOf(cliente.getLineaCredito()),
                    cliente == null ? "" : safe(cliente.getNitFacturacion()),
                    cliente == null ? "" : String.valueOf(cliente.getSaldoActual()),
                    proveedor == null ? "" : safe(proveedor.getEmpresa()),
                    tipoUsuario(cliente, proveedor, propietario)
            };
        }

        return response;
    }

    private static String tipoUsuario(Cliente cliente, Proveedor proveedor, Propietario propietario) {
        if (cliente != null) {
            return "CLIENTE";
        }
        if (proveedor != null) {
            return "PROVEEDOR";
        }
        if (propietario != null) {
            return "PROPIETARIO";
        }
        return "USUARIO";
    }
}
