package com.tecnoweb.correo.core.models;

import com.tecnoweb.correo.core.database.Db;
import com.tecnoweb.correo.core.database.Filtros;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

public class Categoria {
    public static final int NOMBRE_MIN = 2;
    public static final int NOMBRE_MAX = 100;
    public static final int DESCRIPCION_MAX = 1000;

    private static final String COLUMNAS = "id, nombre, descripcion, activo, fecha_creacion, fecha_actualizacion";

    private Long id;
    private String nombre;
    private String descripcion;
    private boolean activo = true;
    private OffsetDateTime fechaCreacion;
    private OffsetDateTime fechaActualizacion;

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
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

    public static Optional<Categoria> buscarPorId(Long id) {
        return Db.consultarUno("SELECT " + COLUMNAS + " FROM categoria WHERE id = ?", Categoria::desde, id);
    }

    public static List<Categoria> listar() {
        return Db.consultar("SELECT " + COLUMNAS + " FROM categoria ORDER BY id", Categoria::desde);
    }

    public static List<Categoria> listarFiltrado(Boolean activo, String buscar, int limite, int desplazamiento) {
        Filtros filtros = filtros(activo, buscar);
        return Db.consultar("SELECT " + COLUMNAS + " FROM categoria" + filtros.donde() + " ORDER BY id LIMIT ? OFFSET ?",
                Categoria::desde, filtros.parametrosCon(limite, desplazamiento));
    }

    public static long contarFiltrado(Boolean activo, String buscar) {
        Filtros filtros = filtros(activo, buscar);
        return Db.consultarUno("SELECT count(*) FROM categoria" + filtros.donde(), fila -> fila.getLong(1),
                filtros.parametros()).orElse(0L);
    }

    private static Filtros filtros(Boolean activo, String buscar) {
        return new Filtros().siHay(activo, "activo = ?", activo).buscar(buscar, "nombre", "descripcion");
    }

    public static Optional<Categoria> buscarPorNombre(String nombre) {
        return Db.consultarUno("SELECT " + COLUMNAS + " FROM categoria WHERE UPPER(nombre) = UPPER(?)", Categoria::desde, nombre);
    }

    public Categoria crear() {
        return Db.consultarUno(
                "INSERT INTO categoria (nombre, descripcion, activo, fecha_creacion, fecha_actualizacion) "
                        + "VALUES (?, ?, ?, now(), now()) RETURNING " + COLUMNAS,
                Categoria::desde,
                nombre,
                descripcion,
                activo)
                .orElseThrow();
    }

    public Categoria actualizar() {
        return Db.consultarUno(
                "UPDATE categoria SET nombre = ?, descripcion = ?, activo = ?, fecha_actualizacion = now() WHERE id = ? RETURNING " + COLUMNAS,
                Categoria::desde,
                nombre,
                descripcion,
                activo,
                id)
                .orElseThrow(() -> new IllegalStateException("No existe Categoria para actualizar"));
    }

    public boolean eliminar() {
        return Db.ejecutar("DELETE FROM categoria WHERE id = ?", id) > 0;
    }

    private static Categoria desde(ResultSet fila) throws SQLException {
        Categoria categoria = new Categoria();
        categoria.setId(fila.getObject("id", Long.class));
        categoria.setNombre(fila.getString("nombre"));
        categoria.setDescripcion(fila.getString("descripcion"));
        categoria.setActivo(fila.getBoolean("activo"));
        categoria.setFechaCreacion(fila.getObject("fecha_creacion", OffsetDateTime.class));
        categoria.setFechaActualizacion(fila.getObject("fecha_actualizacion", OffsetDateTime.class));
        return categoria;
    }
}
