package com.tecnoweb.correo.modules.notificacion;

import static com.tecnoweb.correo.core.comandos.FormatoRespuesta.fecha;
import static com.tecnoweb.correo.core.comandos.FormatoRespuesta.recortar;

import com.tecnoweb.correo.core.comandos.Comando;
import com.tecnoweb.correo.core.comandos.Pagina;
import com.tecnoweb.correo.core.comandos.Paginacion;
import com.tecnoweb.correo.core.comandos.Respuesta;
import com.tecnoweb.correo.core.models.Notificacion;
import com.tecnoweb.correo.core.validacion.Validador;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.json.JSONException;
import org.json.JSONObject;

public class NotificacionControlador {
    private static final int TIPO_MAX = 60;
    private static final int MENSAJE_EN_TABLA = 100;

    private final NotificacionServicio servicio;

    public NotificacionControlador(NotificacionServicio servicio) {
        this.servicio = servicio;
    }

    public Respuesta listar(Comando comando, String correoRemitente) {
        comando.verificarParametros("leida", "tipo", "pagina", "limite");
        Validador v = new Validador(comando::valor);
        Boolean leida = v.campo("leida").booleano().valor();
        String tipo = v.campo("tipo").texto().minCaracteres(1).maxCaracteres(TIPO_MAX).valor();
        Paginacion paginacion = Paginacion.desde(v);
        v.verificar();
        Pagina<NotificacionServicio.Entrada> pagina = servicio.listar(servicio.remitente(correoRemitente).getCi(),
                leida, tipo, paginacion);
        List<List<String>> filas = pagina.registros().stream()
                .map(e -> List.of(String.valueOf(e.notificacion().getId()), e.notificacion().getTipo(),
                        e.notificacion().getTitulo(), recortar(e.notificacion().getMensaje(), MENSAJE_EN_TABLA),
                        fecha(e.notificacion().getFechaCreacion()), e.estabaLeida() ? "Leída" : "Nueva"))
                .toList();
        return new Respuesta.Tabla(pagina.titulo("Notificaciones"),
                List.of("Id", "Tipo", "Título", "Mensaje", "Fecha", "Estado"), filas);
    }

    public Respuesta ver(Comando comando, String correoRemitente) {
        comando.verificarParametros("id");
        Validador v = new Validador(comando::valor);
        Long id = v.campo("id").numero().requerido().minimo(1).valor();
        v.verificar();
        NotificacionServicio.Entrada entrada = servicio.ver(id, servicio.remitente(correoRemitente).getCi());
        Notificacion notificacion = entrada.notificacion();
        Map<String, String> campos = new LinkedHashMap<>();
        campos.put("Id", String.valueOf(notificacion.getId()));
        campos.put("Tipo", notificacion.getTipo());
        campos.put("Título", notificacion.getTitulo());
        campos.put("Mensaje", notificacion.getMensaje());
        campos.put("Fecha", fecha(notificacion.getFechaCreacion()));
        campos.put("Estado", entrada.estabaLeida() ? "Ya estaba leída" : "Nueva; ahora quedó leída");
        agregarDatos(campos, notificacion.getDatos());
        return new Respuesta.Detalle("Notificación " + id, campos);
    }

    /** Cada dato del JSON (el código del ticket, la prioridad…) sale como una fila de la ficha. */
    private void agregarDatos(Map<String, String> campos, String datos) {
        if (datos == null || datos.isBlank()) {
            return;
        }
        try {
            JSONObject json = new JSONObject(datos);
            for (String clave : json.keySet()) {
                campos.put("Dato: " + clave, String.valueOf(json.get(clave)));
            }
        } catch (JSONException ex) {
            campos.put("Datos", datos);
        }
    }
}
