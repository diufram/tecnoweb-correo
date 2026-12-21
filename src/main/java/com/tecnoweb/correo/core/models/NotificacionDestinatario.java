package com.tecnoweb.correo.core.models;

import com.tecnoweb.correo.core.database.Db;
import com.tecnoweb.correo.core.database.Filtros;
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

    /** Las notificaciones de un usuario: las no leídas primero y luego las más nuevas. */
    public static List<NotificacionDestinatario> listarDeUsuario(String usuarioCi, Boolean leida, String tipo,
            int limite, int desplazamiento) {
        Filtros filtros = filtros(usuarioCi, leida, tipo);
        return Db.consultar("SELECT " + COLUMNAS + " FROM notificacion_destinatario nd "
                + "JOIN notificacion n ON n.id = nd.notificacion_id" + filtros.donde()
                + " ORDER BY nd.leida ASC, n.fecha_creacion DESC, n.id DESC LIMIT ? OFFSET ?",
                NotificacionDestinatario::desde, filtros.parametrosCon(limite, desplazamiento));
    }

    public static long contarDeUsuario(String usuarioCi, Boolean leida, String tipo) {
        Filtros filtros = filtros(usuarioCi, leida, tipo);
        return Db.consultarUno("SELECT count(*) FROM notificacion_destinatario nd "
                + "JOIN notificacion n ON n.id = nd.notificacion_id" + filtros.donde(), fila -> fila.getLong(1),
                filtros.parametros()).orElse(0L);
    }

    private static Filtros filtros(String usuarioCi, Boolean leida, String tipo) {
        return new Filtros().agregar("nd.usuario_ci = ?", usuarioCi)
                .siHay(leida, "nd.leida = ?", leida)
                .siHay(tipo, "n.tipo = ?", tipo);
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
