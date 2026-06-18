package com.tecnoweb.correo.modules.proveedores;

import com.tecnoweb.correo.shared.core.dto.ResponseDTO;
import com.tecnoweb.correo.shared.infra.db.models.Proveedor;
import com.tecnoweb.correo.shared.infra.email.MailCredentials;
import com.tecnoweb.correo.shared.infra.email.SMTPService;
import java.util.List;

public class ProveedorService {

    private final ProveedorRepository proveedorRepository;

    public ProveedorService() {
        this.proveedorRepository = new ProveedorRepository();
    }

    public void listarProveedores(String email, MailCredentials credentials) {
        SMTPService smtpService = new SMTPService(credentials);
        try {
            List<Proveedor> proveedores = proveedorRepository.listarProveedores();
            smtpService.mensaje(email, new ResponseDTO("Lista de proveedores", proveedoresToResponse(proveedores), null));
        } catch (Exception e) {
            smtpService.mensaje(email, new ResponseDTO("Lista de proveedores", null, "Error al listar proveedores: " + e.getMessage()));
        }
    }

    private static String safe(String value) {
        return value == null ? "" : value;
    }

    private static String[][] proveedoresToResponse(List<Proveedor> proveedores) {
        String[][] response = new String[proveedores.size() + 1][5];
        response[0] = new String[]{"ID", "NOMBRE", "EMPRESA", "EMAIL", "TELEFONO"};
        for (int i = 0; i < proveedores.size(); i++) {
            Proveedor proveedor = proveedores.get(i);
            response[i + 1] = new String[]{
                    String.valueOf(proveedor.getId()),
                    safe(proveedor.getName()),
                    safe(proveedor.getEmpresa()),
                    safe(proveedor.getEmail()),
                    safe(proveedor.getTelefono())
            };
        }
        return response;
    }
}
