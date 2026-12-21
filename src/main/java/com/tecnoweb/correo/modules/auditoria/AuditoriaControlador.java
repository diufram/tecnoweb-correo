package com.tecnoweb.correo.modules.auditoria;

import static com.tecnoweb.correo.core.comandos.FormatoRespuesta.fecha;
import static com.tecnoweb.correo.core.comandos.FormatoRespuesta.vacioSiNulo;

import com.tecnoweb.correo.core.comandos.Comando;
import com.tecnoweb.correo.core.comandos.Pagina;
import com.tecnoweb.correo.core.comandos.Paginacion;
import com.tecnoweb.correo.core.comandos.Respuesta;
import com.tecnoweb.correo.core.models.InteraccionBot;
import com.tecnoweb.correo.core.models.InteraccionMensaje;
import com.tecnoweb.correo.core.models.Usuario;
import com.tecnoweb.correo.core.validacion.ErrorValidacion;
import com.tecnoweb.correo.core.validacion.Validador;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public class AuditoriaControlador {
    private static final String ESTADOS = "^(NO_RESUELTO|RESUELTO|ESCALADO)$";

    private final AuditoriaServicio servicio;

    public AuditoriaControlador(AuditoriaServicio servicio) {
        this.servicio = servicio;
    }

    public Respuesta listar(Comando comando, String correoRemitente) {
        comando.verificarParametros("estado", "usuario_ci", "desde", "hasta", "pagina", "limite");
        Validador v = new Validador(comando::valor);
        String estado = v.campo("estado").texto().patron(ESTADOS, "debe ser NO_RESUELTO, RESUELTO o ESCALADO").valor();
        String usuarioCi = v.campo("usuario_ci").texto().minCaracteres(Usuario.CI_MIN).maxCaracteres(Usuario.CI_MAX)
                .valor();
        LocalDate desde = v.campo("desde").fecha().valor();
        LocalDate hasta = v.campo("hasta").fecha().valor();
        Paginacion paginacion = Paginacion.desde(v);
        v.verificar();
        if (desde != null && hasta != null && desde.isAfter(hasta)) {
            throw new ErrorValidacion(Map.of("desde", "no puede ser posterior a 'hasta'"));
        }
        Pagina<InteraccionBot.Resumen> pagina = servicio
                .listar(new InteraccionBot.FiltroAuditoria(estado, usuarioCi, desde, hasta), paginacion);
        List<List<String>> filas = pagina.registros().stream()
                .map(r -> List.of(String.valueOf(r.conversacion().getId()), solicitante(r.conversacion()),
                        r.conversacion().getEstado(), String.valueOf(r.mensajes()),
                        fecha(r.conversacion().getFechaCreacion())))
                .toList();
        return new Respuesta.Tabla(pagina.titulo("Conversaciones del bot"),
                List.of("Id", "Solicitante", "Estado", "Mensajes", "Fecha"), filas);
    }

    public Respuesta ver(Comando comando, String correoRemitente) {
        comando.verificarParametros("id");
        Validador v = new Validador(comando::valor);
        Long id = v.campo("id").numero().requerido().minimo(1).valor();
        v.verificar();
        AuditoriaServicio.VistaDeConversacion vista = servicio.ver(id);
        InteraccionBot c = vista.conversacion();
        Map<String, String> campos = new LinkedHashMap<>();
        campos.put("Id", String.valueOf(c.getId()));
        campos.put("Solicitante", solicitante(c));
        campos.put("Estado", c.getEstado());
        campos.put("Fecha", fecha(c.getFechaCreacion()));
        campos.put("Mensajes", String.valueOf(vista.mensajes().size()));
        List<List<String>> filas = vista.mensajes().stream().map(this::filaDeMensaje).toList();
        return new Respuesta.Compuesta("Conversación " + id, List.of(
                new Respuesta.Detalle("Datos de la conversación", campos),
                new Respuesta.Tabla("Mensajes", List.of("Orden", "De", "Mensaje", "Fecha"), filas)));
    }

    private List<String> filaDeMensaje(InteraccionMensaje m) {
        String de = "BOT".equals(m.getOrigen()) ? "Bot" : "Solicitante";
        return List.of(String.valueOf(m.getOrden()), de, vacioSiNulo(m.getContenido()), fecha(m.getFechaCreacion()));
    }

    private String solicitante(InteraccionBot c) {
        Usuario u = c.getUsuario();
        return u == null ? "—" : (u.getNombre() + " " + vacioSiNulo(u.getApellido())).trim() + " (CI " + u.getCi() + ")";
    }
}
