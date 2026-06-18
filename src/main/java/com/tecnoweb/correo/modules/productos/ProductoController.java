package com.tecnoweb.correo.modules.productos;

import com.tecnoweb.correo.shared.core.dto.ResponseDTO;

public class ProductoController {

    private final ProductoService productoService;

    public ProductoController() {
        this.productoService = new ProductoService();
    }

    public ResponseDTO crear(String[][] data, String email) {
        return productoService.crear(data, email);
    }

    public ResponseDTO modificar(Long id, String[][] data, String email) {
        return productoService.modificar(id, data, email);
    }

    public ResponseDTO desactivar(Long id, String email) {
        return productoService.desactivar(id, email);
    }

    public ResponseDTO listarProductos(String email) {
        return productoService.listarProductos(email);
    }
}
