package com.tecnoweb.correo.modules.categoria;

import com.tecnoweb.correo.core.dto.Limites;
import com.tecnoweb.correo.core.comandos.ErrorComando;
import com.tecnoweb.correo.core.database.models.Categoria;
import com.tecnoweb.correo.core.dto.ComandoDTO;
import com.tecnoweb.correo.core.dto.RespuestaDTO;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

public class CategoriaServicio {
    private static final String[] ENCABEZADO = {"Id", "Nombre", "Descripcion", "Activo"};

    private final CategoriaRepositorio repositorio;

    public CategoriaServicio(CategoriaRepositorio repositorio) {
        this.repositorio = repositorio;
    }

    public RespuestaDTO listar(ComandoDTO comando) {
        comando.verificarCantidad(1);
        Optional<Boolean> activo = comando.campo(0, "activo").opcional().booleano();
        List<Categoria> categorias = activo.isPresent() ? repositorio.listarPorActivo(activo.get()) : repositorio.listar();
        return armarRespuesta("Categorias", categorias);
    }

    public RespuestaDTO mostrar(ComandoDTO comando) {
        comando.verificarCantidad(1);
        long id = comando.campo(0, "categoria_id").entero();
        Categoria categoria = repositorio.buscarPorId(id)
                .orElseThrow(() -> new ErrorComando("No se encontró la categoría con id " + id + "."));
        return armarRespuesta("Categoria " + id, List.of(categoria));
    }

    public RespuestaDTO registrar(ComandoDTO comando) {
        comando.verificarCantidad(2);
        String nombre = comando.campo(0, "nombre").texto(Limites.NOMBRE_CATEGORIA_MIN, Limites.NOMBRE_CATEGORIA_MAX);
        Optional<String> descripcion = comando.campo(1, "descripcion").opcional().texto(Limites.TEXTO_MIN, Limites.TEXTO_MAX);

        Categoria categoria = new Categoria();
        categoria.setNombre(nombre);
        categoria.setDescripcion(descripcion.orElse(null));
        categoria.setActivo(true);
        return armarRespuesta("Categoria Registrada", List.of(repositorio.crear(categoria)));
    }

    public RespuestaDTO actualizar(ComandoDTO comando) {
        comando.verificarCantidad(4);
        long id = comando.campo(0, "categoria_id").entero();
        Optional<String> nombre = comando.campo(1, "nombre").opcional().texto(Limites.NOMBRE_CATEGORIA_MIN, Limites.NOMBRE_CATEGORIA_MAX);
        Optional<String> descripcion = comando.campo(2, "descripcion").opcional().texto(Limites.TEXTO_MIN, Limites.TEXTO_MAX);
        Optional<Boolean> activo = comando.campo(3, "activo").opcional().booleano();
        if (nombre.isEmpty() && descripcion.isEmpty() && activo.isEmpty()) {
            throw new ErrorComando("Indica al menos un campo para actualizar.");
        }
        Categoria categoria = repositorio.buscarPorId(id)
                .orElseThrow(() -> new ErrorComando("No se encontró la categoría con id " + id + "."));

        nombre.ifPresent(categoria::setNombre);
        descripcion.ifPresent(categoria::setDescripcion);
        if (activo.isPresent()) {
            categoria.setActivo(activo.get());
        }
        repositorio.actualizar(categoria);
        return armarRespuesta("Categoria Actualizada", List.of(categoria));
    }

    public RespuestaDTO desactivar(ComandoDTO comando) {
        comando.verificarCantidad(1);
        long id = comando.campo(0, "categoria_id").entero();
        Categoria categoria = repositorio.buscarPorId(id)
                .orElseThrow(() -> new ErrorComando("No se encontró la categoría con id " + id + "."));

        repositorio.desactivar(id);
        categoria.setActivo(false);
        return armarRespuesta("Categoria Desactivada", List.of(categoria));
    }

    private static RespuestaDTO armarRespuesta(String titulo, List<Categoria> categorias) {
        List<String[]> filas = new ArrayList<>();
        filas.add(ENCABEZADO);
        for (Categoria categoria : categorias) {
            filas.add(new String[] {
                    String.valueOf(categoria.getId()), categoria.getNombre(), categoria.getDescripcion() == null ? "" : categoria.getDescripcion(), categoria.isActivo() ? "sí" : "no"
            });
        }
        return new RespuestaDTO(titulo, filas.toArray(new String[0][]), null);
    }
}
