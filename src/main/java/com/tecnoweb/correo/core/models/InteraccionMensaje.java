package com.tecnoweb.correo.core.models;

import com.tecnoweb.correo.core.database.Db;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

public class InteraccionMensaje {
    private static final String COLUMNAS = "id, interaccion_bot_id, orden, origen, contenido, fecha_creacion";

    private Long id;
    private Long interaccionBotId;
    private InteraccionBot interaccionBot;
    private Integer orden;
    private String origen;
    private String contenido;
    private OffsetDateTime fechaCreacion;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public Long getInteraccionBotId() {
        return interaccionBotId;
    }

    public void setInteraccionBotId(Long interaccionBotId) {
        this.interaccionBotId = interaccionBotId;
        this.interaccionBot = null;
    }

    public InteraccionBot getInteraccionBot() {
        if (interaccionBot == null && interaccionBotId != null) {
            interaccionBot = InteraccionBot.buscarPorId(interaccionBotId).orElse(null);
        }
        return interaccionBot;
    }

    public void setInteraccionBot(InteraccionBot interaccionBot) {
        this.interaccionBot = interaccionBot;
        this.interaccionBotId = interaccionBot == null ? null : interaccionBot.getId();
    }

    public Integer getOrden() {
        return orden;
    }

    public void setOrden(Integer orden) {
        this.orden = orden;
    }

    public String getOrigen() {
        return origen;
    }

    public void setOrigen(String origen) {
        this.origen = origen;
    }

    public String getContenido() {
        return contenido;
    }

    public void setContenido(String contenido) {
        this.contenido = contenido;
    }

    public OffsetDateTime getFechaCreacion() {
        return fechaCreacion;
    }

    public void setFechaCreacion(OffsetDateTime fechaCreacion) {
        this.fechaCreacion = fechaCreacion;
    }

    public static Optional<InteraccionMensaje> buscarPorId(Long id) {
        return Db.consultarUno("SELECT " + COLUMNAS + " FROM interaccion_mensaje WHERE id = ?", InteraccionMensaje::desde, id);
    }

    public static List<InteraccionMensaje> listarPorInteraccion(Long interaccionBotId) {
        return Db.consultar("SELECT " + COLUMNAS + " FROM interaccion_mensaje WHERE interaccion_bot_id = ? "
                + "ORDER BY orden ASC", InteraccionMensaje::desde, interaccionBotId);
    }

    public static int maximoOrden(Long interaccionBotId) {
        return Db.consultarUno("SELECT COALESCE(MAX(orden), 0) FROM interaccion_mensaje WHERE interaccion_bot_id = ?",
                fila -> fila.getInt(1), interaccionBotId).orElse(0);
    }

    public static List<InteraccionMensaje> listar() {
        return Db.consultar("SELECT " + COLUMNAS + " FROM interaccion_mensaje ORDER BY id", InteraccionMensaje::desde);
    }

    public InteraccionMensaje crear() {
        return Db.consultarUno(
                "INSERT INTO interaccion_mensaje (interaccion_bot_id, orden, origen, contenido, fecha_creacion) "
                        + "VALUES (?, ?, ?, ?, now()) RETURNING " + COLUMNAS,
                InteraccionMensaje::desde,
                interaccionBotId,
                orden,
                origen,
                contenido)
                .orElseThrow();
    }

    public InteraccionMensaje actualizar() {
        return Db.consultarUno(
                "UPDATE interaccion_mensaje SET interaccion_bot_id = ?, orden = ?, origen = ?, contenido = ? WHERE id = ? RETURNING " + COLUMNAS,
                InteraccionMensaje::desde,
                interaccionBotId,
                orden,
                origen,
                contenido,
                id)
                .orElseThrow(() -> new IllegalStateException("No existe InteraccionMensaje para actualizar"));
    }

    public boolean eliminar() {
        return Db.ejecutar("DELETE FROM interaccion_mensaje WHERE id = ?", id) > 0;
    }

    private static InteraccionMensaje desde(ResultSet fila) throws SQLException {
        InteraccionMensaje interaccionMensaje = new InteraccionMensaje();
        interaccionMensaje.setId(fila.getObject("id", Long.class));
        interaccionMensaje.setInteraccionBotId(fila.getObject("interaccion_bot_id", Long.class));
        interaccionMensaje.setOrden(fila.getObject("orden", Integer.class));
        interaccionMensaje.setOrigen(fila.getString("origen"));
        interaccionMensaje.setContenido(fila.getString("contenido"));
        interaccionMensaje.setFechaCreacion(fila.getObject("fecha_creacion", OffsetDateTime.class));
        return interaccionMensaje;
    }
}
