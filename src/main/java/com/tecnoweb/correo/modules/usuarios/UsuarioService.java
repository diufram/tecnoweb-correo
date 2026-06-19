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
            String tipo = safe(getValue(data, "tipo")).toLowerCase();
            String nombre = safe(getValue(data, "nombre"));
            String email = safe(getValue(data, "email"));
            String ciNit = safe(getValue(data, "ci_nit"));
            String direccion = safe(getValue(data, "direccion"));
            String telefono = safe(getValue(data, "telefono"));

            if (!"cliente".equals(tipo) && !"proveedor".equals(tipo)) {
                return new ResponseDTO("Crear usuario", null, "tipo es obligatorio y debe ser cliente o proveedor");
            }
            if (nombre.isBlank() || email.isBlank() || ciNit.isBlank() || direccion.isBlank() || telefono.isBlank()) {
                return new ResponseDTO("Crear usuario", null, "nombre, email, ci_nit, direccion y telefono son obligatorios");
            }

            Usuario usuario;
            if ("cliente".equals(tipo)) {
                String nitFacturacion = safe(getValue(data, "nit_facturacion"));
                if (nitFacturacion.isBlank()) {
                    return new ResponseDTO("Crear usuario", null, "nit_facturacion es obligatorio para cliente");
                }
                Cliente cliente = new Cliente();
                cliente.setNitFacturacion(nitFacturacion);
                cliente.setLineaCredito(parseDoubleOrDefault(getValue(data, "linea_credito"), 0.0));
                cliente.setSaldoActual(parseDoubleOrDefault(getValue(data, "saldo_actual"), 0.0));
                usuario = cliente;
            } else {
                String empresa = safe(getValue(data, "empresa"));
                if (empresa.isBlank()) {
                    return new ResponseDTO("Crear usuario", null, "empresa es obligatorio para proveedor");
                }
                Proveedor proveedor = new Proveedor();
                proveedor.setEmpresa(empresa);
                usuario = proveedor;
            }

            usuario.setName(nombre);
            usuario.setEmail(email);
            usuario.setCiNit(ciNit);
            usuario.setDireccion(direccion);
            usuario.setTelefono(telefono);

            Usuario created = usuarioRepository.create(usuario);
            auditoriaService.registrarAccion("CREAR_USUARIO", resumenUsuario(created), created);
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
            Usuario usuario = usuarioRepository.findById(id);
            if (usuario == null || usuario instanceof Propietario) {
                return new ResponseDTO("Modificar usuario", null, "Usuario no encontrado");
            }

            String nombre = getValue(data, "nombre");
            if (nombre != null && !nombre.isBlank()) {
                usuario.setName(nombre);
            }

            String email = getValue(data, "email");
            if (email != null && !email.isBlank()) {
                usuario.setEmail(email);
            }

            String ciNit = getValue(data, "ci_nit");
            if (ciNit != null && !ciNit.isBlank()) {
                usuario.setCiNit(ciNit);
            }

            String direccion = getValue(data, "direccion");
            if (direccion != null) {
                usuario.setDireccion(direccion);
            }

            String telefono = getValue(data, "telefono");
            if (telefono != null) {
                usuario.setTelefono(telefono);
            }

            if (usuario instanceof Cliente cliente) {
                String nitFacturacion = getValue(data, "nit_facturacion");
                if (nitFacturacion != null && !nitFacturacion.isBlank()) {
                    cliente.setNitFacturacion(nitFacturacion);
                }

                String lineaCredito = getValue(data, "linea_credito");
                if (lineaCredito != null && !lineaCredito.isBlank()) {
                    cliente.setLineaCredito(parseDoubleOrDefault(lineaCredito, cliente.getLineaCredito()));
                }

                String saldoActual = getValue(data, "saldo_actual");
                if (saldoActual != null && !saldoActual.isBlank()) {
                    cliente.setSaldoActual(parseDoubleOrDefault(saldoActual, cliente.getSaldoActual()));
                }
            } else if (usuario instanceof Proveedor proveedor) {
                String empresa = getValue(data, "empresa");
                if (empresa != null && !empresa.isBlank()) {
                    proveedor.setEmpresa(empresa);
                }
            }

            Usuario updated = usuarioRepository.modificar(usuario);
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
            Usuario usuario = usuarioRepository.findById(id);
            if (usuario == null || usuario instanceof Propietario) {
                return new ResponseDTO("Desactivar usuario", null, "Usuario no encontrado");
            }

            auditoriaService.registrarAccion("DESACTIVAR_USUARIO", resumenUsuario(usuario), usuario);
            boolean deactivated = usuarioRepository.desactivar(id);
            if (!deactivated) {
                return new ResponseDTO("Desactivar usuario", null, "Usuario no encontrado");
            }

            return new ResponseDTO("Desactivar usuario", usuarioToResponse(usuario), null);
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

    private static String resumenUsuario(Usuario usuario) {
        return "ID: " + usuario.getId()
                + ", nombre: " + safe(usuario.getName())
                + ", email: " + safe(usuario.getEmail())
                + ", ci_nit: " + safe(usuario.getCiNit())
                + ", tipo: " + tipoUsuario(usuario);
    }

    private static String[][] usuarioToResponse(Usuario usuario) {
        Cliente cliente = usuario instanceof Cliente ? (Cliente) usuario : null;
        Proveedor proveedor = usuario instanceof Proveedor ? (Proveedor) usuario : null;
        Propietario propietario = usuario instanceof Propietario ? (Propietario) usuario : null;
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
                        "EMPRESA",
                        "TIPO"
                },
                {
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
                }
        };
    }

    private static String tipoUsuario(Usuario usuario) {
        if (usuario instanceof Cliente) {
            return "CLIENTE";
        }
        if (usuario instanceof Proveedor) {
            return "PROVEEDOR";
        }
        if (usuario instanceof Propietario) {
            return "PROPIETARIO";
        }
        return "USUARIO";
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
