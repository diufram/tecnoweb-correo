package com.tecnoweb.correo.modules.productos;

import com.tecnoweb.correo.shared.core.dto.ResponseDTO;

public class ProductoController {

    private final ProductoService productoService;

    public ProductoController() {
        this.productoService = new ProductoService();
    }

    public ResponseDTO crear(String[][] data) {
        return productoService.crear(data);
    }

    public ResponseDTO modificar(Long id, String[][] data) {
        return productoService.modificar(id, data);
    }

    public ResponseDTO listarProductos() {
        return productoService.listarProductos();
    }
}
