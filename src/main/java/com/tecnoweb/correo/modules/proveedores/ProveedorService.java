package com.tecnoweb.correo.modules.proveedores;

import com.tecnoweb.correo.shared.core.dto.ResponseDTO;
import com.tecnoweb.correo.shared.infra.db.models.Proveedor;
import java.util.List;

public class ProveedorService {

    private final ProveedorRepository proveedorRepository;

    public ProveedorService() {
        this.proveedorRepository = new ProveedorRepository();
    }

    public ResponseDTO listarProveedores() {
        try {
            List<Proveedor> proveedores = proveedorRepository.listarProveedores();
            String[][] response = new String[proveedores.size() + 1][8];
            response[0] = new String[]{"ID", "CI_NIT", "NOMBRE", "EMAIL", "DIRECCION", "TELEFONO", "EMPRESA", "TIPO"};

            for (int i = 0; i < proveedores.size(); i++) {
                Proveedor proveedor = proveedores.get(i);
                response[i + 1] = new String[]{
                    String.valueOf(proveedor.getId()),
                    safe(proveedor.getCiNit()),
                    safe(proveedor.getName()),
                    safe(proveedor.getEmail()),
                    safe(proveedor.getDireccion()),
                    safe(proveedor.getTelefono()),
                    safe(proveedor.getEmpresa()),
                    "PROVEEDOR"
                };
            }

            return new ResponseDTO("Lista de proveedores", response, null);
        } catch (Exception e) {
            return new ResponseDTO("Lista de proveedores", null, "Error al listar proveedores: " + e.getMessage());
        }
    }

    private static String safe(String value) {
        return value == null ? "" : value;
    }
}
