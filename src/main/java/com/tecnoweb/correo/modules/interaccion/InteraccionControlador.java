package com.tecnoweb.correo.modules.interaccion;

import com.tecnoweb.correo.core.comandos.Comando;
import com.tecnoweb.correo.core.comandos.Respuesta;
import com.tecnoweb.correo.core.models.InteraccionMensaje;
import com.tecnoweb.correo.core.validacion.Validador;
import java.time.format.DateTimeFormatter;
import java.util.List;

public class InteraccionControlador {
    static final int MENSAJE_MAX = 2000;
    private static final DateTimeFormatter FORMATO_FECHA = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    private final InteraccionServicio servicio;

    public InteraccionControlador(InteraccionServicio servicio) {
        this.servicio = servicio;
    }

    public Respuesta crear(Comando comando, String correoRemitente) {
        comando.verificarParametros("mensaje");
        Validador v = new Validador(comando::valor);
        String mensaje = v.campo("mensaje").texto().requerido().minCaracteres(1).maxCaracteres(MENSAJE_MAX)
                .patron("(?s).*\\S.*", "no puede estar vacío").valor();
        v.verificar();
        InteraccionServicio.Turno turno = servicio.conversar(correoRemitente, mensaje.trim());
        return new Respuesta.Mensaje("Asistente de Soporte", turno.respuesta());
    }

    public Respuesta ver(Comando comando, String correoRemitente) {
        comando.verificarParametros();
        InteraccionServicio.Conversacion conversacion = servicio.ultimaConversacion(correoRemitente);
        List<List<String>> filas = conversacion.mensajes().stream()
                .map(mensaje -> List.of(String.valueOf(mensaje.getOrden()), autorDe(mensaje), mensaje.getContenido(),
                        mensaje.getFechaCreacion().format(FORMATO_FECHA)))
                .toList();
        return new Respuesta.Tabla("Conversación (" + conversacion.interaccion().getEstado() + ")",
                List.of("#", "Quién", "Mensaje", "Fecha"), filas);
    }

    private String autorDe(InteraccionMensaje mensaje) {
        return "BOT".equals(mensaje.getOrigen()) ? "Asistente" : "Tú";
    }
}
