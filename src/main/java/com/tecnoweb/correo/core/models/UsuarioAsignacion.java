package com.tecnoweb.correo.core.models;

import com.tecnoweb.correo.core.database.Db;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

public class UsuarioAsignacion {
    private static final String COLUMNAS = "asignacion_id, usuario_ci, rol_participacion, fecha_accion";

    private Long asignacionId;
    private Asignacion asignacion;
    private String usuarioCi;
    private Usuario usuario;
    private String rolParticipacion;
    private OffsetDateTime fechaAccion;

    public Long getAsignacionId() {
        return asignacionId;
    }

    public void setAsignacionId(Long asignacionId) {
        this.asignacionId = asignacionId;
        this.asignacion = null;
    }

    public Asignacion getAsignacion() {
        if (asignacion == null && asignacionId != null) {
            asignacion = Asignacion.buscarPorId(asignacionId).orElse(null);
        }
        return asignacion;
    }

    public void setAsignacion(Asignacion asignacion) {
        this.asignacion = asignacion;
        this.asignacionId = asignacion == null ? null : asignacion.getId();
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

    public String getRolParticipacion() {
        return rolParticipacion;
    }

    public void setRolParticipacion(String rolParticipacion) {
        this.rolParticipacion = rolParticipacion;
    }

    public OffsetDateTime getFechaAccion() {
        return fechaAccion;
    }

    public void setFechaAccion(OffsetDateTime fechaAccion) {
        this.fechaAccion = fechaAccion;
    }

    public static Optional<UsuarioAsignacion> buscarPorId(Long asignacionId, String usuarioCi) {
        return Db.consultarUno("SELECT " + COLUMNAS + " FROM usuario_asignacion WHERE asignacion_id = ? AND usuario_ci = ?", UsuarioAsignacion::desde, asignacionId, usuarioCi);
    }

    public static List<UsuarioAsignacion> listarPorAsignacion(Long asignacionId) {
        return Db.consultar("SELECT " + COLUMNAS + " FROM usuario_asignacion WHERE asignacion_id = ? ORDER BY fecha_accion",
                UsuarioAsignacion::desde, asignacionId);
    }

    public static List<UsuarioAsignacion> listar() {
        return Db.consultar("SELECT " + COLUMNAS + " FROM usuario_asignacion ORDER BY asignacion_id, usuario_ci", UsuarioAsignacion::desde);
    }

    public UsuarioAsignacion crear() {
        return Db.consultarUno(
                "INSERT INTO usuario_asignacion (asignacion_id, usuario_ci, rol_participacion, fecha_accion) "
                        + "VALUES (?, ?, ?, COALESCE(?, now())) RETURNING " + COLUMNAS,
                UsuarioAsignacion::desde,
                asignacionId,
                usuarioCi,
                rolParticipacion,
                fechaAccion)
                .orElseThrow();
    }

    public UsuarioAsignacion actualizar() {
        return Db.consultarUno(
                "UPDATE usuario_asignacion SET rol_participacion = ?, fecha_accion = ? WHERE asignacion_id = ? AND usuario_ci = ? RETURNING " + COLUMNAS,
                UsuarioAsignacion::desde,
                rolParticipacion,
                fechaAccion,
                asignacionId,
                usuarioCi)
                .orElseThrow(() -> new IllegalStateException("No existe UsuarioAsignacion para actualizar"));
    }

    public boolean eliminar() {
        return Db.ejecutar("DELETE FROM usuario_asignacion WHERE asignacion_id = ? AND usuario_ci = ?", asignacionId, usuarioCi) > 0;
    }

    private static UsuarioAsignacion desde(ResultSet fila) throws SQLException {
        UsuarioAsignacion usuarioAsignacion = new UsuarioAsignacion();
        usuarioAsignacion.setAsignacionId(fila.getObject("asignacion_id", Long.class));
        usuarioAsignacion.setUsuarioCi(fila.getString("usuario_ci"));
        usuarioAsignacion.setRolParticipacion(fila.getString("rol_participacion"));
        usuarioAsignacion.setFechaAccion(fila.getObject("fecha_accion", OffsetDateTime.class));
        return usuarioAsignacion;
    }
}
