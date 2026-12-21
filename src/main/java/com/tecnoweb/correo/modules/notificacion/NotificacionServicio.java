package com.tecnoweb.correo.modules.notificacion;

import com.tecnoweb.correo.core.comandos.ErrorPermiso;
import com.tecnoweb.correo.core.comandos.Pagina;
import com.tecnoweb.correo.core.comandos.Paginacion;
import com.tecnoweb.correo.core.database.Db;
import com.tecnoweb.correo.core.errores.ErrorNoEncontrado;
import com.tecnoweb.correo.core.models.Notificacion;
import com.tecnoweb.correo.core.models.NotificacionDestinatario;
import com.tecnoweb.correo.core.models.Usuario;
import java.time.OffsetDateTime;
import java.util.ArrayList;
import java.util.List;

public class NotificacionServicio {
    /** Una notificación y si ya estaba leída antes de que esta consulta la marcara. */
    public record Entrada(Notificacion notificacion, boolean estabaLeida) {
    }

    public Usuario remitente(String correo) {
        return Usuario.buscarPorCorreo(correo).orElseThrow(ErrorPermiso::new);
    }

    /**
     * Lista las notificaciones del usuario y marca como leídas las que muestra, en la misma transacción. Solo se
     * marcan las de la página que se devuelve; cada entrada conserva si estaba leída antes, para saber cuáles eran
     * nuevas.
     */
    public Pagina<Entrada> listar(String usuarioCi, Boolean leida, String tipo, Paginacion paginacion) {
        return Db.transaccion(() -> {
            List<NotificacionDestinatario> filas = NotificacionDestinatario.listarDeUsuario(usuarioCi, leida, tipo,
                    paginacion.limite(), paginacion.desplazamiento());
            List<Entrada> entradas = new ArrayList<>();
            for (NotificacionDestinatario fila : filas) {
                entradas.add(new Entrada(fila.getNotificacion(), fila.isLeida()));
                marcarComoLeida(fila);
            }
            return new Pagina<>(entradas, NotificacionDestinatario.contarDeUsuario(usuarioCi, leida, tipo),
                    paginacion.pagina(), paginacion.limite());
        });
    }

    /** Una notificación ajena responde "no encontrada" para no revelar que existe. */
    public Entrada ver(Long id, String usuarioCi) {
        return Db.transaccion(() -> {
            NotificacionDestinatario fila = NotificacionDestinatario.buscarPorId(id, usuarioCi)
                    .orElseThrow(() -> new ErrorNoEncontrado("No existe la notificación " + id + "."));
            Entrada entrada = new Entrada(fila.getNotificacion(), fila.isLeida());
            marcarComoLeida(fila);
            return entrada;
        });
    }

    private void marcarComoLeida(NotificacionDestinatario fila) {
        if (!fila.isLeida()) {
            fila.setLeida(true);
            fila.setFechaLeida(OffsetDateTime.now());
            fila.actualizar();
        }
    }
}
