package com.tecnoweb.correo.core.models;

import com.tecnoweb.correo.core.database.Db;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

public class Faq {
    private static final String COLUMNAS = "id, usuario_ci, pregunta, respuesta, activo, fecha_creacion, fecha_actualizacion";

    private Long id;
    private String usuarioCi;
    private Usuario usuario;
    private String pregunta;
    private String respuesta;
    private boolean activo = true;
    private OffsetDateTime fechaCreacion;
    private OffsetDateTime fechaActualizacion;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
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

    public String getPregunta() {
        return pregunta;
    }

    public void setPregunta(String pregunta) {
        this.pregunta = pregunta;
    }

    public String getRespuesta() {
        return respuesta;
    }

    public void setRespuesta(String respuesta) {
        this.respuesta = respuesta;
    }

    public boolean isActivo() {
        return activo;
    }

    public void setActivo(boolean activo) {
        this.activo = activo;
    }

    public OffsetDateTime getFechaCreacion() {
        return fechaCreacion;
    }

    public void setFechaCreacion(OffsetDateTime fechaCreacion) {
        this.fechaCreacion = fechaCreacion;
    }

    public OffsetDateTime getFechaActualizacion() {
        return fechaActualizacion;
    }

    public void setFechaActualizacion(OffsetDateTime fechaActualizacion) {
        this.fechaActualizacion = fechaActualizacion;
    }

    public static Optional<Faq> buscarPorId(Long id) {
        return Db.consultarUno("SELECT " + COLUMNAS + " FROM faq WHERE id = ?", Faq::desde, id);
    }

    public static List<Faq> listarActivas() {
        return Db.consultar("SELECT " + COLUMNAS + " FROM faq WHERE activo = TRUE ORDER BY id", Faq::desde);
    }

    public static List<Faq> listar() {
        return Db.consultar("SELECT " + COLUMNAS + " FROM faq ORDER BY id", Faq::desde);
    }

    public Faq crear() {
        return Db.consultarUno(
                "INSERT INTO faq (usuario_ci, pregunta, respuesta, activo, fecha_creacion, fecha_actualizacion) "
                        + "VALUES (?, ?, ?, ?, now(), now()) RETURNING " + COLUMNAS,
                Faq::desde,
                usuarioCi,
                pregunta,
                respuesta,
                activo)
                .orElseThrow();
    }

    public Faq actualizar() {
        return Db.consultarUno(
                "UPDATE faq SET usuario_ci = ?, pregunta = ?, respuesta = ?, activo = ?, fecha_actualizacion = now() WHERE id = ? RETURNING " + COLUMNAS,
                Faq::desde,
                usuarioCi,
                pregunta,
                respuesta,
                activo,
                id)
                .orElseThrow(() -> new IllegalStateException("No existe Faq para actualizar"));
    }

    public boolean eliminar() {
        return Db.ejecutar("DELETE FROM faq WHERE id = ?", id) > 0;
    }

    private static Faq desde(ResultSet fila) throws SQLException {
        Faq faq = new Faq();
        faq.setId(fila.getObject("id", Long.class));
        faq.setUsuarioCi(fila.getString("usuario_ci"));
        faq.setPregunta(fila.getString("pregunta"));
        faq.setRespuesta(fila.getString("respuesta"));
        faq.setActivo(fila.getBoolean("activo"));
        faq.setFechaCreacion(fila.getObject("fecha_creacion", OffsetDateTime.class));
        faq.setFechaActualizacion(fila.getObject("fecha_actualizacion", OffsetDateTime.class));
        return faq;
    }
}
