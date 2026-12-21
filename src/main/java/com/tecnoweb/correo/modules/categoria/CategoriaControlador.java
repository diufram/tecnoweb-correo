package com.tecnoweb.correo.modules.categoria;

import static com.tecnoweb.correo.core.comandos.FormatoRespuesta.fecha;
import static com.tecnoweb.correo.core.comandos.FormatoRespuesta.recortar;
import static com.tecnoweb.correo.core.comandos.FormatoRespuesta.siNo;
import static com.tecnoweb.correo.core.comandos.FormatoRespuesta.vacioSiNulo;

import com.tecnoweb.correo.core.comandos.Comando;
import com.tecnoweb.correo.core.comandos.Pagina;
import com.tecnoweb.correo.core.comandos.Paginacion;
import com.tecnoweb.correo.core.comandos.Respuesta;
import com.tecnoweb.correo.core.models.Categoria;
import com.tecnoweb.correo.core.validacion.Validador;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class CategoriaControlador {
    private static final int DESCRIPCION_EN_TABLA = 80;

    private final CategoriaServicio servicio;

    public CategoriaControlador(CategoriaServicio servicio) {
        this.servicio = servicio;
    }

    public Respuesta listar(Comando comando, String correoRemitente) {
        comando.verificarParametros("activo", "buscar", "pagina", "limite");
        Validador v = new Validador(comando::valor);
        Boolean activo = v.campo("activo").booleano().valor();
        String buscar = v.campo("buscar").texto().minCaracteres(1).maxCaracteres(100).valor();
        Paginacion paginacion = Paginacion.desde(v);
        v.verificar();
        Pagina<Categoria> pagina = servicio.listar(activo, buscar, paginacion);
        List<List<String>> filas = pagina.registros().stream()
                .map(c -> List.of(String.valueOf(c.getId()), c.getNombre(),
                        recortar(vacioSiNulo(c.getDescripcion()), DESCRIPCION_EN_TABLA), siNo(c.isActivo())))
                .toList();
        return new Respuesta.Tabla(pagina.titulo("Categorías"), List.of("Id", "Nombre", "Descripción", "Activa"),
                filas);
    }

    public Respuesta ver(Comando comando, String correoRemitente) {
        comando.verificarParametros("id");
        return detalleDe("Categoría", servicio.ver(leerId(comando)));
    }

    public Respuesta insertar(Comando comando, String correoRemitente) {
        comando.verificarParametros("nombre", "descripcion");
        Validador v = new Validador(comando::valor);
        String nombre = v.campo("nombre").texto().requerido()
                .minCaracteres(Categoria.NOMBRE_MIN).maxCaracteres(Categoria.NOMBRE_MAX).valor();
        String descripcion = v.campo("descripcion").texto().requerido()
                .minCaracteres(1).maxCaracteres(Categoria.DESCRIPCION_MAX).valor();
        v.verificar();
        return detalleDe("Categoría Creada", servicio.insertar(nombre, descripcion));
    }

    public Respuesta actualizar(Comando comando, String correoRemitente) {
        comando.verificarParametros("id", "nombre", "descripcion", "activo");
        Validador v = new Validador(comando::valor);
        Long id = v.campo("id").numero().requerido().minimo(1).valor();
        String nombre = v.campo("nombre").texto()
                .minCaracteres(Categoria.NOMBRE_MIN).maxCaracteres(Categoria.NOMBRE_MAX).valor();
        String descripcion = v.campo("descripcion").texto()
                .minCaracteres(1).maxCaracteres(Categoria.DESCRIPCION_MAX).valor();
        Boolean activo = v.campo("activo").booleano().valor();
        v.verificar();
        return detalleDe("Categoría Actualizada", servicio.actualizar(id, nombre, descripcion, activo));
    }

    public Respuesta desactivar(Comando comando, String correoRemitente) {
        comando.verificarParametros("id");
        return detalleDe("Categoría Desactivada", servicio.desactivar(leerId(comando)));
    }

    private Long leerId(Comando comando) {
        Validador v = new Validador(comando::valor);
        Long id = v.campo("id").numero().requerido().minimo(1).valor();
        v.verificar();
        return id;
    }

    private Respuesta detalleDe(String titulo, Categoria categoria) {
        Map<String, String> campos = new LinkedHashMap<>();
        campos.put("Id", String.valueOf(categoria.getId()));
        campos.put("Nombre", categoria.getNombre());
        campos.put("Descripción", vacioSiNulo(categoria.getDescripcion()));
        campos.put("Activa", siNo(categoria.isActivo()));
        campos.put("Creada", fecha(categoria.getFechaCreacion()));
        campos.put("Actualizada", fecha(categoria.getFechaActualizacion()));
        return new Respuesta.Detalle(titulo, campos);
    }
}
