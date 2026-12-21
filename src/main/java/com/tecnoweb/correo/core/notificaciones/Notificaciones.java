package com.tecnoweb.correo.core.notificaciones;

import com.tecnoweb.correo.core.models.Notificacion;
import com.tecnoweb.correo.core.models.NotificacionDestinatario;
import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.Map;
import org.json.JSONObject;

/**
 * Guarda una notificación (el texto y los datos de lo ocurrido) y una fila por cada usuario que debe verla.
 * Enviarla por correo es otra tarea; aquí solo se registra.
 */
public final class Notificaciones {
    private Notificaciones() {
    }

    /** Un mismo usuario recibe la notificación una sola vez aunque se repita en la lista. */
    public static void guardar(String tipo, String titulo, String mensaje, Map<String, Object> datos,
            Collection<String> destinatariosCi) {
        LinkedHashSet<String> destinatarios = new LinkedHashSet<>(destinatariosCi);
        if (destinatarios.isEmpty()) {
            return;
        }
        Notificacion notificacion = new Notificacion();
        notificacion.setTipo(tipo);
        notificacion.setTitulo(titulo);
        notificacion.setMensaje(mensaje);
        notificacion.setDatos(new JSONObject(datos).toString());
        Notificacion guardada = notificacion.crear();
        for (String ci : destinatarios) {
            NotificacionDestinatario destinatario = new NotificacionDestinatario();
            destinatario.setNotificacionId(guardada.getId());
            destinatario.setUsuarioCi(ci);
            destinatario.crear();
        }
    }
}
