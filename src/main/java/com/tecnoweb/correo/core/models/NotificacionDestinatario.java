package com.tecnoweb.correo.core.models;

import com.tecnoweb.correo.core.database.Db;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

public class NotificacionDestinatario {
    private static final String COLUMNAS = "notificacion_id, usuario_ci, leida, fecha_leida";

    private Long notificacionId;
    private Notificacion notificacion;
    private String usuarioCi;
    private Usuario usuario;
    private boolean leida = false;
    private OffsetDateTime fechaLeida;

    public Long getNotificacionId() {
        return notificacionId;
    }

    public void setNotificacionId(Long notificacionId) {
        this.notificacionId = notificacionId;
        this.notificacion = null;
    }

    public Notificacion getNotificacion() {
        if (notificacion == null && notificacionId != null) {
            notificacion = Notificacion.buscarPorId(notificacionId).orElse(null);
        }
        return notificacion;
    }

    public void setNotificacion(Notificacion notificacion) {
        this.notificacion = notificacion;
        this.notificacionId = notificacion == null ? null : notificacion.getId();
    }

    public String getUsuarioCi() {
        return usuarioCi;
    }

    public void setUsuarioCi(String usuarioCi) {
        this.usuarioCi = usuarioCi;
        this.usuario = null;
    }

    public Usuario getUsuario() {
        if (usuario == null && usuarioCi != null) {
            usuario = Usuario.buscarPorCi(usuarioCi).orElse(null);
        }
        return usuario;
    }

    public void setUsuario(Usuario usuario) {
        this.usuario = usuario;
        this.usuarioCi = usuario == null ? null : usuario.getCi();
    }

    public boolean isLeida() {
        return leida;
    }

    public void setLeida(boolean leida) {
        this.leida = leida;
    }

    public OffsetDateTime getFechaLeida() {
        return fechaLeida;
    }

    public void setFechaLeida(OffsetDateTime fechaLeida) {
        this.fechaLeida = fechaLeida;
    }

    public static Optional<NotificacionDestinatario> buscarPorId(Long notificacionId, String usuarioCi) {
        return Db.consultarUno("SELECT " + COLUMNAS + " FROM notificacion_destinatario WHERE notificacion_id = ? AND usuario_ci = ?", NotificacionDestinatario::desde, notificacionId, usuarioCi);
    }

    public static List<NotificacionDestinatario> listar() {
        return Db.consultar("SELECT " + COLUMNAS + " FROM notificacion_destinatario ORDER BY notificacion_id, usuario_ci", NotificacionDestinatario::desde);
    }

    public NotificacionDestinatario crear() {
        return Db.consultarUno(
                "INSERT INTO notificacion_destinatario (notificacion_id, usuario_ci, leida, fecha_leida) "
                        + "VALUES (?, ?, ?, ?) RETURNING " + COLUMNAS,
                NotificacionDestinatario::desde,
                notificacionId,
                usuarioCi,
                leida,
                fechaLeida)
                .orElseThrow();
    }

    public NotificacionDestinatario actualizar() {
        return Db.consultarUno(
                "UPDATE notificacion_destinatario SET leida = ?, fecha_leida = ? WHERE notificacion_id = ? AND usuario_ci = ? RETURNING " + COLUMNAS,
                NotificacionDestinatario::desde,
                leida,
                fechaLeida,
                notificacionId,
                usuarioCi)
                .orElseThrow(() -> new IllegalStateException("No existe NotificacionDestinatario para actualizar"));
    }

    public boolean eliminar() {
        return Db.ejecutar("DELETE FROM notificacion_destinatario WHERE notificacion_id = ? AND usuario_ci = ?", notificacionId, usuarioCi) > 0;
    }

    private static NotificacionDestinatario desde(ResultSet fila) throws SQLException {
        NotificacionDestinatario notificacionDestinatario = new NotificacionDestinatario();
        notificacionDestinatario.setNotificacionId(fila.getObject("notificacion_id", Long.class));
        notificacionDestinatario.setUsuarioCi(fila.getString("usuario_ci"));
        notificacionDestinatario.setLeida(fila.getBoolean("leida"));
        notificacionDestinatario.setFechaLeida(fila.getObject("fecha_leida", OffsetDateTime.class));
        return notificacionDestinatario;
    }
}
