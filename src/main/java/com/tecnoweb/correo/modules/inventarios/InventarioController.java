package com.tecnoweb.correo.modules.inventarios;

import com.tecnoweb.correo.shared.core.dto.ResponseDTO;

public class InventarioController {

    private final InventarioService inventarioService;

    public InventarioController() {
        this.inventarioService = new InventarioService();
    }

    public ResponseDTO getComprasPendientes() {
        return inventarioService.getComprasPendientes();
    }
}
