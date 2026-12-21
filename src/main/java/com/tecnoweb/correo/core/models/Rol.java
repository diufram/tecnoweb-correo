package com.tecnoweb.correo.core.models;

import com.tecnoweb.correo.core.database.Db;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

public class Rol {
    public static final int CODIGO_MAX = 20;

    private static final String COLUMNAS = "codigo, nombre, descripcion, es_interno, fecha_creacion, fecha_actualizacion";

    private String codigo;
    private String nombre;
    private String descripcion;
    private boolean esInterno;
    private OffsetDateTime fechaCreacion;
    private OffsetDateTime fechaActualizacion;

    public String getCodigo() {
        return codigo;
    }

    public void setCodigo(String codigo) {
        this.codigo = codigo;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public void setDescripcion(String descripcion) {
        this.descripcion = descripcion;
    }

    public boolean isEsInterno() {
        return esInterno;
    }

    public void setEsInterno(boolean esInterno) {
        this.esInterno = esInterno;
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

    public static Optional<Rol> buscarPorCodigo(String codigo) {
        return Db.consultarUno("SELECT " + COLUMNAS + " FROM rol WHERE UPPER(codigo) = UPPER(?)", Rol::desde, codigo);
    }

    public static List<Rol> listar() {
        return Db.consultar("SELECT " + COLUMNAS + " FROM rol ORDER BY codigo", Rol::desde);
    }

    public static Optional<Rol> buscarPorNombre(String nombre) {
        return Db.consultarUno("SELECT " + COLUMNAS + " FROM rol WHERE UPPER(nombre) = UPPER(?)", Rol::desde, nombre);
    }

    public Rol crear() {
        return Db.consultarUno(
                "INSERT INTO rol (codigo, nombre, descripcion, es_interno, fecha_creacion, fecha_actualizacion) "
                        + "VALUES (?, ?, ?, ?, now(), now()) RETURNING " + COLUMNAS,
                Rol::desde,
                codigo,
                nombre,
                descripcion,
                esInterno)
                .orElseThrow();
    }

    public Rol actualizar() {
        return Db.consultarUno(
                "UPDATE rol SET nombre = ?, descripcion = ?, es_interno = ?, fecha_actualizacion = now() WHERE UPPER(codigo) = UPPER(?) RETURNING " + COLUMNAS,
                Rol::desde,
                nombre,
                descripcion,
                esInterno,
                codigo)
                .orElseThrow(() -> new IllegalStateException("No existe Rol para actualizar"));
    }

    public boolean eliminar() {
        return Db.ejecutar("DELETE FROM rol WHERE UPPER(codigo) = UPPER(?)", codigo) > 0;
    }

    private static Rol desde(ResultSet fila) throws SQLException {
        Rol rol = new Rol();
        rol.setCodigo(fila.getString("codigo"));
        rol.setNombre(fila.getString("nombre"));
        rol.setDescripcion(fila.getString("descripcion"));
        rol.setEsInterno(fila.getBoolean("es_interno"));
        rol.setFechaCreacion(fila.getObject("fecha_creacion", OffsetDateTime.class));
        rol.setFechaActualizacion(fila.getObject("fecha_actualizacion", OffsetDateTime.class));
        return rol;
    }
}
