package com.tecnoweb.correo.modules.interaccion;

import com.tecnoweb.correo.core.comandos.ErrorPermiso;
import com.tecnoweb.correo.core.database.Db;
import com.tecnoweb.correo.core.errores.ErrorNoEncontrado;
import com.tecnoweb.correo.core.llm.MensajeChat;
import com.tecnoweb.correo.core.models.InteraccionBot;
import com.tecnoweb.correo.core.models.InteraccionMensaje;
import com.tecnoweb.correo.core.models.Usuario;
import java.time.Duration;
import java.time.OffsetDateTime;
import java.util.List;

public class  InteraccionServicio {
    static final Duration INACTIVIDAD = Duration.ofHours(2);
    static final int MAXIMO_MENSAJES_DE_CONTEXTO = 20;
    static final String MENSAJE_DE_DESPEDIDA = "¡Me alegra haberte ayudado! Si necesitas algo más, escríbeme cuando "
            + "quieras y empezaremos una conversación nueva.";

    private static final String NO_RESUELTO = "NO_RESUELTO";
    private static final String RESUELTO = "RESUELTO";
    private static final String ORIGEN_USUARIO = "USUARIO";
    private static final String ORIGEN_BOT = "BOT";

    public record Turno(Long interaccionId, String respuesta, boolean resuelta) {
    }

    public record Conversacion(InteraccionBot interaccion, List<InteraccionMensaje> mensajes) {
    }

    private final BotDeSoporte bot;

    public InteraccionServicio(BotDeSoporte bot) {
        this.bot = bot;
    }

    /**
     * Agrega el mensaje a la conversación abierta del solicitante (o abre una) y devuelve la respuesta del bot.
     * La consulta al modelo va fuera de toda transacción porque es lenta y externa.
     */
    public Turno conversar(String correoRemitente, String mensaje) {
        Usuario solicitante = buscarSolicitante(correoRemitente);
        Long interaccionId = guardarMensajeDelUsuario(solicitante.getCi(), mensaje);
        if (PalabrasDeCierre.indicaCierre(mensaje)) {
            return cerrar(interaccionId);
        }
        String respuesta = pedirRespuesta(interaccionId);
        guardarRespuestaDelBot(interaccionId, respuesta);
        return new Turno(interaccionId, respuesta, false);
    }

    public Conversacion ultimaConversacion(String correoRemitente) {
        Usuario solicitante = buscarSolicitante(correoRemitente);
        InteraccionBot interaccion = InteraccionBot.buscarUltimaDeUsuario(solicitante.getCi())
                .orElseThrow(() -> new ErrorNoEncontrado("Todavía no tienes conversaciones con el asistente. "
                        + "Envía CREATE_INTERACCION[mensaje=\"tu consulta\"] para empezar."));
        return new Conversacion(interaccion, InteraccionMensaje.listarPorInteraccion(interaccion.getId()));
    }

    /** Pasa a RESUELTO las conversaciones sin respuesta del solicitante en las últimas 2 horas. No envía correo. */
    public int cerrarInactivas() {
        return InteraccionBot.cerrarInactivas(OffsetDateTime.now().minus(INACTIVIDAD));
    }

    private Long guardarMensajeDelUsuario(String ci, String mensaje) {
        return Db.transaccion(() -> {
            InteraccionBot interaccion = InteraccionBot.buscarUltimaDeUsuario(ci)
                    .flatMap(ultima -> InteraccionBot.bloquearPorId(ultima.getId()))
                    .filter(abierta -> NO_RESUELTO.equals(abierta.getEstado()))
                    .orElseGet(() -> abrirNueva(ci));
            agregarMensaje(interaccion.getId(), ORIGEN_USUARIO, mensaje);
            return interaccion.getId();
        });
    }

    private Turno cerrar(Long interaccionId) {
        return Db.transaccion(() -> {
            InteraccionBot interaccion = InteraccionBot.bloquearPorId(interaccionId).orElseThrow();
            agregarMensaje(interaccionId, ORIGEN_BOT, MENSAJE_DE_DESPEDIDA);
            interaccion.setEstado(RESUELTO);
            interaccion.actualizar();
            return new Turno(interaccionId, MENSAJE_DE_DESPEDIDA, true);
        });
    }

    private void guardarRespuestaDelBot(Long interaccionId, String respuesta) {
        Db.transaccion(() -> {
            InteraccionBot.bloquearPorId(interaccionId).orElseThrow();
            agregarMensaje(interaccionId, ORIGEN_BOT, respuesta);
            return null;
        });
    }

    private String pedirRespuesta(Long interaccionId) {
        List<InteraccionMensaje> historial = InteraccionMensaje.listarPorInteraccion(interaccionId);
        List<InteraccionMensaje> recientes = historial.subList(
                Math.max(0, historial.size() - MAXIMO_MENSAJES_DE_CONTEXTO), historial.size());
        List<MensajeChat> mensajes = recientes.stream()
                .map(m -> ORIGEN_BOT.equals(m.getOrigen())
                        ? MensajeChat.deAsistente(m.getContenido())
                        : MensajeChat.deUsuario(m.getContenido()))
                .toList();
        return bot.responder(mensajes).texto();
    }

    private InteraccionBot abrirNueva(String ci) {
        InteraccionBot nueva = new InteraccionBot();
        nueva.setUsuarioCi(ci);
        nueva.setEstado(NO_RESUELTO);
        return nueva.crear();
    }

    private void agregarMensaje(Long interaccionId, String origen, String contenido) {
        InteraccionMensaje mensaje = new InteraccionMensaje();
        mensaje.setInteraccionBotId(interaccionId);
        mensaje.setOrden(InteraccionMensaje.maximoOrden(interaccionId) + 1);
        mensaje.setOrigen(origen);
        mensaje.setContenido(contenido);
        mensaje.crear();
    }

    private Usuario buscarSolicitante(String correoRemitente) {
        Usuario usuario = Usuario.buscarPorCorreo(correoRemitente).orElseThrow(ErrorPermiso::new);
        if (!usuario.isActivo() || usuario.getRol().isEsInterno()) {
            throw new ErrorPermiso();
        }
        return usuario;
    }
}
