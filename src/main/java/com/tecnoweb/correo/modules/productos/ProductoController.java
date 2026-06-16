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

    public ResponseDTO crear(String[][] data, String emailUsuario) {
        return productoService.crear(data, emailUsuario);
    }

    public ResponseDTO modificar(Long id, String[][] data, String emailUsuario) {
        return productoService.modificar(id, data, emailUsuario);
    }

    public ResponseDTO listarProductos() {
        return productoService.listarProductos();
    }

    public ResponseDTO desactivar(Long id, String emailUsuario) {
        return productoService.desactivar(id, emailUsuario);
    }
}
