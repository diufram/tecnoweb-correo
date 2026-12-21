package com.tecnoweb.correo.core.models;

import com.tecnoweb.correo.core.database.Db;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

public class UsuarioPrioridad {
    private static final String COLUMNAS = "usuario_ci, prioridad_codigo, asignado_en";

    private String usuarioCi;
    private Usuario usuario;
    private String prioridadCodigo;
    private Prioridad prioridad;
    private OffsetDateTime asignadoEn;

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

    public String getPrioridadCodigo() {
        return prioridadCodigo;
    }

    public void setPrioridadCodigo(String prioridadCodigo) {
        this.prioridadCodigo = prioridadCodigo;
        this.prioridad = null;
    }

    public Prioridad getPrioridad() {
        if (prioridad == null && prioridadCodigo != null) {
            prioridad = Prioridad.buscarPorCodigo(prioridadCodigo).orElse(null);
        }
        return prioridad;
    }

    public void setPrioridad(Prioridad prioridad) {
        this.prioridad = prioridad;
        this.prioridadCodigo = prioridad == null ? null : prioridad.getCodigo();
    }

    public OffsetDateTime getAsignadoEn() {
        return asignadoEn;
    }

    public void setAsignadoEn(OffsetDateTime asignadoEn) {
        this.asignadoEn = asignadoEn;
    }

    public static Optional<UsuarioPrioridad> buscarPorId(String usuarioCi, String prioridadCodigo) {
        return Db.consultarUno("SELECT " + COLUMNAS + " FROM usuario_prioridad WHERE usuario_ci = ? AND prioridad_codigo = ?", UsuarioPrioridad::desde, usuarioCi, prioridadCodigo);
    }

    public static List<UsuarioPrioridad> listarPorUsuario(String usuarioCi) {
        return Db.consultar("SELECT " + COLUMNAS + " FROM usuario_prioridad WHERE usuario_ci = ? ORDER BY prioridad_codigo",
                UsuarioPrioridad::desde, usuarioCi);
    }

    public static List<UsuarioPrioridad> listar() {
        return Db.consultar("SELECT " + COLUMNAS + " FROM usuario_prioridad ORDER BY usuario_ci, prioridad_codigo", UsuarioPrioridad::desde);
    }

    public UsuarioPrioridad crear() {
        return Db.consultarUno(
                "INSERT INTO usuario_prioridad (usuario_ci, prioridad_codigo, asignado_en) "
                        + "VALUES (?, ?, COALESCE(?, now())) RETURNING " + COLUMNAS,
                UsuarioPrioridad::desde,
                usuarioCi,
                prioridadCodigo,
                asignadoEn)
                .orElseThrow();
    }

    public UsuarioPrioridad actualizar() {
        return Db.consultarUno(
                "UPDATE usuario_prioridad SET asignado_en = ? WHERE usuario_ci = ? AND prioridad_codigo = ? RETURNING " + COLUMNAS,
                UsuarioPrioridad::desde,
                asignadoEn,
                usuarioCi,
                prioridadCodigo)
                .orElseThrow(() -> new IllegalStateException("No existe UsuarioPrioridad para actualizar"));
    }

    public boolean eliminar() {
        return Db.ejecutar("DELETE FROM usuario_prioridad WHERE usuario_ci = ? AND prioridad_codigo = ?", usuarioCi, prioridadCodigo) > 0;
    }

    private static UsuarioPrioridad desde(ResultSet fila) throws SQLException {
        UsuarioPrioridad usuarioPrioridad = new UsuarioPrioridad();
        usuarioPrioridad.setUsuarioCi(fila.getString("usuario_ci"));
        usuarioPrioridad.setPrioridadCodigo(fila.getString("prioridad_codigo"));
        usuarioPrioridad.setAsignadoEn(fila.getObject("asignado_en", OffsetDateTime.class));
        return usuarioPrioridad;
    }
}
