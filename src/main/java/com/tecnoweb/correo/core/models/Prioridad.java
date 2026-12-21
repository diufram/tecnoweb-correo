package com.tecnoweb.correo.core.models;

import com.tecnoweb.correo.core.database.Db;
import com.tecnoweb.correo.core.database.Filtros;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.time.OffsetDateTime;
import java.util.List;
import java.util.Optional;

public class Prioridad {
    public static final int CODIGO_MAX = 20;
    public static final int NOMBRE_MAX = 50;
    public static final int NOMBRE_MIN = 2;
    public static final int PESO_NIVEL_MAX = 1000;
    public static final int SLA_HORAS_MAX = 10_000;

    private static final String COLUMNAS = "codigo, nombre, peso_nivel, sla_horas_resolucion, activo, fecha_creacion, fecha_actualizacion";

    private String codigo;
    private String nombre;
    private Integer pesoNivel;
    private Integer slaHorasResolucion;
    private boolean activo = true;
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

    public Integer getPesoNivel() {
        return pesoNivel;
    }

    public void setPesoNivel(Integer pesoNivel) {
        this.pesoNivel = pesoNivel;
    }

    public Integer getSlaHorasResolucion() {
        return slaHorasResolucion;
    }

    public void setSlaHorasResolucion(Integer slaHorasResolucion) {
        this.slaHorasResolucion = slaHorasResolucion;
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

    public static Optional<Prioridad> buscarPorCodigo(String codigo) {
        return Db.consultarUno("SELECT " + COLUMNAS + " FROM prioridad WHERE codigo = ?", Prioridad::desde, codigo);
    }

    /** Las prioridades en el orden de la cola de atención (1 = más urgente). */
    public static List<Prioridad> listarPorPeso(Boolean activo) {
        Filtros filtros = new Filtros().siHay(activo, "activo = ?", activo);
        return Db.consultar("SELECT " + COLUMNAS + " FROM prioridad" + filtros.donde() + " ORDER BY peso_nivel, codigo",
                Prioridad::desde, filtros.parametros());
    }

    /** La prioridad activa que ya usa ese peso, sin contar la prioridad {@code exceptoCodigo}. */
    public static Optional<Prioridad> buscarActivaConPeso(int pesoNivel, String exceptoCodigo) {
        return Db.consultarUno("SELECT " + COLUMNAS + " FROM prioridad WHERE activo = TRUE AND peso_nivel = ? "
                + "AND codigo <> ?", Prioridad::desde, pesoNivel, exceptoCodigo == null ? "" : exceptoCodigo);
    }

    public static List<Prioridad> listar() {
        return Db.consultar("SELECT " + COLUMNAS + " FROM prioridad ORDER BY codigo", Prioridad::desde);
    }

    public Prioridad crear() {
        return Db.consultarUno(
                "INSERT INTO prioridad (codigo, nombre, peso_nivel, sla_horas_resolucion, activo, fecha_creacion, fecha_actualizacion) "
                        + "VALUES (?, ?, ?, ?, ?, now(), now()) RETURNING " + COLUMNAS,
                Prioridad::desde,
                codigo,
                nombre,
                pesoNivel,
                slaHorasResolucion,
                activo)
                .orElseThrow();
    }

    public Prioridad actualizar() {
        return Db.consultarUno(
                "UPDATE prioridad SET nombre = ?, peso_nivel = ?, sla_horas_resolucion = ?, activo = ?, fecha_actualizacion = now() WHERE codigo = ? RETURNING " + COLUMNAS,
                Prioridad::desde,
                nombre,
                pesoNivel,
                slaHorasResolucion,
                activo,
                codigo)
                .orElseThrow(() -> new IllegalStateException("No existe Prioridad para actualizar"));
    }

    public boolean eliminar() {
        return Db.ejecutar("DELETE FROM prioridad WHERE codigo = ?", codigo) > 0;
    }

    private static Prioridad desde(ResultSet fila) throws SQLException {
        Prioridad prioridad = new Prioridad();
        prioridad.setCodigo(fila.getString("codigo"));
        prioridad.setNombre(fila.getString("nombre"));
        prioridad.setPesoNivel(fila.getObject("peso_nivel", Integer.class));
        prioridad.setSlaHorasResolucion(fila.getObject("sla_horas_resolucion", Integer.class));
        prioridad.setActivo(fila.getBoolean("activo"));
        prioridad.setFechaCreacion(fila.getObject("fecha_creacion", OffsetDateTime.class));
        prioridad.setFechaActualizacion(fila.getObject("fecha_actualizacion", OffsetDateTime.class));
        return prioridad;
    }
}
