package com.tecnoweb.correo.core.models;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import java.time.OffsetDateTime;
import org.hibernate.annotations.Check;
import org.hibernate.annotations.ColumnDefault;

@Entity
@Table(name = "prioridad")
@Check(constraints = "sla_horas_resolucion > 0")
public class Prioridad {
    public static final int CODIGO_MAX = 20;
    public static final int NOMBRE_MAX = 50;

    @Id
    @Column(name = "codigo", nullable = false, length = CODIGO_MAX)
    private String codigo;

    @Column(name = "nombre", nullable = false, length = NOMBRE_MAX)
    private String nombre;

    @Column(name = "peso_nivel", nullable = false, unique = true)
    private Integer pesoNivel;

    @Column(name = "sla_horas_resolucion", nullable = false)
    private Integer slaHorasResolucion;

    @ColumnDefault("true")
    @Column(name = "activo", nullable = false)
    private boolean activo = true;

    @Column(name = "fecha_creacion", nullable = false, updatable = false)
    private OffsetDateTime fechaCreacion;

    @Column(name = "fecha_actualizacion", nullable = false)
    private OffsetDateTime fechaActualizacion;

    @PrePersist
    protected void alCrear() {
        OffsetDateTime ahora = OffsetDateTime.now();
        this.fechaCreacion = ahora;
        this.fechaActualizacion = ahora;
    }

    @PreUpdate
    protected void alActualizar() {
        this.fechaActualizacion = OffsetDateTime.now();
    }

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

    public OffsetDateTime getFechaActualizacion() {
        return fechaActualizacion;
    }

    public void setFechaActualizacion(OffsetDateTime fechaActualizacion) {
        this.fechaActualizacion = fechaActualizacion;
    }
}
