package com.tecnoweb.correo.core.models;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.PreUpdate;
import jakarta.persistence.Table;
import java.time.OffsetDateTime;
import org.hibernate.annotations.ColumnDefault;

@Entity
@Table(name = "usuario")
public class Usuario {
    public static final int CI_MAX = 20;
    public static final int NOMBRE_MAX = 100;
    public static final int APELLIDO_MAX = 100;
    public static final int CORREO_MAX = 150;
    public static final int HASH_CONTRASENIA_MAX = 255;
    public static final int CI_MIN = 5;
    public static final int NOMBRE_MIN = 2;
    public static final int APELLIDO_MIN = 2;
    public static final int CORREO_MIN = 5;
    public static final int CONTRASENIA_MIN = 6;
    public static final int CONTRASENIA_MAX = 50;

    @Id
    @Column(name = "ci", nullable = false, length = CI_MAX)
    private String ci;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "rol_codigo", nullable = false)
    private Rol rol;

    @Column(name = "nombre", nullable = false, length = NOMBRE_MAX)
    private String nombre;

    @Column(name = "apellido", length = APELLIDO_MAX)
    private String apellido;

    @Column(name = "correo", nullable = false, unique = true, length = CORREO_MAX)
    private String correo;

    @Column(name = "contrasenia", length = HASH_CONTRASENIA_MAX)
    private String contrasenia;

    @ColumnDefault("false")
    @Column(name = "sesion", nullable = false)
    private boolean sesion = false;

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

    public String getCi() {
        return ci;
    }

    public void setCi(String ci) {
        this.ci = ci;
    }

    public Rol getRol() {
        return rol;
    }

    public void setRol(Rol rol) {
        this.rol = rol;
    }

    public String getNombre() {
        return nombre;
    }

    public void setNombre(String nombre) {
        this.nombre = nombre;
    }

    public String getApellido() {
        return apellido;
    }

    public void setApellido(String apellido) {
        this.apellido = apellido;
    }

    public String getCorreo() {
        return correo;
    }

    public void setCorreo(String correo) {
        this.correo = correo;
    }

    public String getContrasenia() {
        return contrasenia;
    }

    public void setContrasenia(String contrasenia) {
        this.contrasenia = contrasenia;
    }

    public boolean isSesion() {
        return sesion;
    }

    public void setSesion(boolean sesion) {
        this.sesion = sesion;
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
