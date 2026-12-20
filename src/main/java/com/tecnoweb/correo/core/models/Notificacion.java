package com.tecnoweb.correo.core.models;

import com.tecnoweb.correo.core.database.Db;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

public class Notificacion {
    private static final String COLUMNAS = "id, tipo, titulo, mensaje, datos, fecha_creacion";

    private Long id;
    private String tipo;
    private String titulo;
    private String mensaje;
    private String datos;
    private OffsetDateTime fechaCreacion;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public String getTipo() {
        return tipo;
    }

    public void setTipo(String tipo) {
        this.tipo = tipo;
    }

    public String getTitulo() {
        return titulo;
    }

    public void setTitulo(String titulo) {
        this.titulo = titulo;
    }

    public String getMensaje() {
        return mensaje;
    }

    public void setMensaje(String mensaje) {
        this.mensaje = mensaje;
    }

    public String getDatos() {
        return datos;
    }

    public void setDatos(String datos) {
        this.datos = datos;
    }

    public OffsetDateTime getFechaCreacion() {
        return fechaCreacion;
    }

    public void setFechaCreacion(OffsetDateTime fechaCreacion) {
        this.fechaCreacion = fechaCreacion;
    }

    public static Optional<Notificacion> buscarPorId(Long id) {
        return Db.consultarUno("SELECT " + COLUMNAS + " FROM notificacion WHERE id = ?", Notificacion::desde, id);
    }

    public static List<Notificacion> listar() {
        return Db.consultar("SELECT " + COLUMNAS + " FROM notificacion ORDER BY id", Notificacion::desde);
    }

    public Notificacion crear() {
        return Db.consultarUno(
                "INSERT INTO notificacion (tipo, titulo, mensaje, datos, fecha_creacion) "
                        + "VALUES (?, ?, ?, ?::jsonb, now()) RETURNING " + COLUMNAS,
                Notificacion::desde,
                tipo,
                titulo,
                mensaje,
                datos)
                .orElseThrow();
    }

    public Notificacion actualizar() {
        return Db.consultarUno(
                "UPDATE notificacion SET tipo = ?, titulo = ?, mensaje = ?, datos = ?::jsonb WHERE id = ? RETURNING " + COLUMNAS,
                Notificacion::desde,
                tipo,
                titulo,
                mensaje,
                datos,
                id)
                .orElseThrow(() -> new IllegalStateException("No existe Notificacion para actualizar"));
    }

    public boolean eliminar() {
        return Db.ejecutar("DELETE FROM notificacion WHERE id = ?", id) > 0;
    }

    private static Notificacion desde(ResultSet fila) throws SQLException {
        Notificacion notificacion = new Notificacion();
        notificacion.setId(fila.getObject("id", Long.class));
        notificacion.setTipo(fila.getString("tipo"));
        notificacion.setTitulo(fila.getString("titulo"));
        notificacion.setMensaje(fila.getString("mensaje"));
        notificacion.setDatos(fila.getString("datos"));
        notificacion.setFechaCreacion(fila.getObject("fecha_creacion", OffsetDateTime.class));
        return notificacion;
    }
}
