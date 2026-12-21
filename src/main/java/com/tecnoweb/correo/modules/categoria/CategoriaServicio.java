package com.tecnoweb.correo.modules.categoria;

import com.tecnoweb.correo.core.comandos.Pagina;
import com.tecnoweb.correo.core.comandos.Paginacion;
import com.tecnoweb.correo.core.database.Db;
import com.tecnoweb.correo.core.errores.ErrorAplicacion;
import com.tecnoweb.correo.core.errores.ErrorNoEncontrado;
import com.tecnoweb.correo.core.models.Categoria;

public class CategoriaServicio {
    public Pagina<Categoria> listar(Boolean activo, String buscar, Paginacion paginacion) {
        return new Pagina<>(
                Categoria.listarFiltrado(activo, buscar, paginacion.limite(), paginacion.desplazamiento()),
                Categoria.contarFiltrado(activo, buscar), paginacion.pagina(), paginacion.limite());
    }

    public Categoria ver(Long id) {
        return buscar(id);
    }

    public Categoria insertar(String nombre, String descripcion) {
        return Db.transaccion(() -> {
            exigirNombreLibre(nombre, null);
            Categoria categoria = new Categoria();
            categoria.setNombre(nombre);
            categoria.setDescripcion(descripcion);
            categoria.setActivo(true);
            return categoria.crear();
        });
    }

    public Categoria actualizar(Long id, String nombre, String descripcion, Boolean activo) {
        return Db.transaccion(() -> {
            Categoria categoria = buscar(id);
            if (nombre != null) {
                exigirNombreLibre(nombre, id);
                categoria.setNombre(nombre);
            }
            if (descripcion != null) {
                categoria.setDescripcion(descripcion);
            }
            if (activo != null) {
                categoria.setActivo(activo);
            }
            return categoria.actualizar();
        });
    }

    /** No borra (RN-05): la categoría sigue en los tickets y en las competencias antiguos. */
    public Categoria desactivar(Long id) {
        return Db.transaccion(() -> {
            Categoria categoria = buscar(id);
            categoria.setActivo(false);
            return categoria.actualizar();
        });
    }

    private Categoria buscar(Long id) {
        return Categoria.buscarPorId(id)
                .orElseThrow(() -> new ErrorNoEncontrado("No existe una categoría con id " + id + "."));
    }

    private void exigirNombreLibre(String nombre, Long idPropio) {
        Categoria.buscarPorNombre(nombre).filter(existente -> !existente.getId().equals(idPropio))
                .ifPresent(existente -> {
                    throw new ErrorAplicacion("Ya existe la categoría '" + existente.getNombre() + "' (id "
                            + existente.getId() + ").");
                });
    }
}
