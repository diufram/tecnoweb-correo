package com.tecnoweb.correo.modules.proveedores;

import com.tecnoweb.correo.shared.core.dto.ResponseDTO;

public class ProveedorController {

    private final ProveedorService proveedorService;

    public ProveedorController() {
        this.proveedorService = new ProveedorService();
    }

    public ResponseDTO listarProveedores(String email) {
        return proveedorService.listarProveedores(email);
    }
}
