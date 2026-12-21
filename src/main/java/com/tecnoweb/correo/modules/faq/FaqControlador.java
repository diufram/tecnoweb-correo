package com.tecnoweb.correo.modules.faq;

import static com.tecnoweb.correo.core.comandos.FormatoRespuesta.fecha;
import static com.tecnoweb.correo.core.comandos.FormatoRespuesta.recortar;
import static com.tecnoweb.correo.core.comandos.FormatoRespuesta.siNo;
import static com.tecnoweb.correo.core.comandos.FormatoRespuesta.vacioSiNulo;

import com.tecnoweb.correo.core.comandos.Comando;
import com.tecnoweb.correo.core.comandos.Pagina;
import com.tecnoweb.correo.core.comandos.Paginacion;
import com.tecnoweb.correo.core.comandos.Respuesta;
import com.tecnoweb.correo.core.models.Faq;
import com.tecnoweb.correo.core.models.Usuario;
import com.tecnoweb.correo.core.validacion.Validador;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class FaqControlador {
    private static final int RESPUESTA_EN_TABLA = 80;

    private final FaqServicio servicio;

    public FaqControlador(FaqServicio servicio) {
        this.servicio = servicio;
    }

    public Respuesta listar(Comando comando, String correoRemitente) {
        comando.verificarParametros("activo", "buscar", "pagina", "limite");
        Validador v = new Validador(comando::valor);
        Boolean activo = v.campo("activo").booleano().valor();
        String buscar = v.campo("buscar").texto().minCaracteres(1).maxCaracteres(100).valor();
        Paginacion paginacion = Paginacion.desde(v);
        v.verificar();
        Pagina<Faq> pagina = servicio.listar(activo, buscar, paginacion);
        List<List<String>> filas = pagina.registros().stream()
                .map(f -> List.of(String.valueOf(f.getId()), f.getPregunta(),
                        recortar(f.getRespuesta(), RESPUESTA_EN_TABLA), siNo(f.isActivo())))
                .toList();
        return new Respuesta.Tabla(pagina.titulo("Preguntas frecuentes"),
                List.of("Id", "Pregunta", "Respuesta", "Activa"), filas);
    }

    public Respuesta ver(Comando comando, String correoRemitente) {
        comando.verificarParametros("id");
        return detalleDe("Pregunta Frecuente", servicio.ver(leerId(comando)));
    }

    public Respuesta insertar(Comando comando, String correoRemitente) {
        comando.verificarParametros("pregunta", "respuesta");
        Validador v = new Validador(comando::valor);
        String pregunta = v.campo("pregunta").texto().requerido()
                .minCaracteres(Faq.PREGUNTA_MIN).maxCaracteres(Faq.PREGUNTA_MAX).valor();
        String respuesta = v.campo("respuesta").texto().requerido()
                .minCaracteres(Faq.RESPUESTA_MIN).maxCaracteres(Faq.RESPUESTA_MAX).valor();
        v.verificar();
        return detalleDe("Pregunta Frecuente Creada", servicio.insertar(pregunta, respuesta, correoRemitente));
    }

    public Respuesta actualizar(Comando comando, String correoRemitente) {
        comando.verificarParametros("id", "pregunta", "respuesta", "activo");
        Validador v = new Validador(comando::valor);
        Long id = v.campo("id").numero().requerido().minimo(1).valor();
        String pregunta = v.campo("pregunta").texto()
                .minCaracteres(Faq.PREGUNTA_MIN).maxCaracteres(Faq.PREGUNTA_MAX).valor();
        String respuesta = v.campo("respuesta").texto()
                .minCaracteres(Faq.RESPUESTA_MIN).maxCaracteres(Faq.RESPUESTA_MAX).valor();
        Boolean activo = v.campo("activo").booleano().valor();
        v.verificar();
        return detalleDe("Pregunta Frecuente Actualizada", servicio.actualizar(id, pregunta, respuesta, activo));
    }

    public Respuesta desactivar(Comando comando, String correoRemitente) {
        comando.verificarParametros("id");
        return detalleDe("Pregunta Frecuente Desactivada", servicio.desactivar(leerId(comando)));
    }

    private Long leerId(Comando comando) {
        Validador v = new Validador(comando::valor);
        Long id = v.campo("id").numero().requerido().minimo(1).valor();
        v.verificar();
        return id;
    }

    private Respuesta detalleDe(String titulo, Faq faq) {
        Usuario autor = faq.getUsuario();
        Map<String, String> campos = new LinkedHashMap<>();
        campos.put("Id", String.valueOf(faq.getId()));
        campos.put("Pregunta", faq.getPregunta());
        campos.put("Respuesta", faq.getRespuesta());
        campos.put("Autor", autor == null ? faq.getUsuarioCi()
                : autor.getNombre() + " " + vacioSiNulo(autor.getApellido()) + " (CI " + autor.getCi() + ")");
        campos.put("Activa", siNo(faq.isActivo()));
        campos.put("Creada", fecha(faq.getFechaCreacion()));
        campos.put("Actualizada", fecha(faq.getFechaActualizacion()));
        return new Respuesta.Detalle(titulo, campos);
    }
}
