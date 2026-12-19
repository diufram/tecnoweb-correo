package com.tecnoweb.correo.core.models;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import jakarta.persistence.UniqueConstraint;
import java.time.OffsetDateTime;
import org.hibernate.annotations.Check;

@Entity
@Table(name = "interaccion_mensaje", uniqueConstraints = @UniqueConstraint(columnNames = {"interaccion_bot_id", "orden"}))
@Check(constraints = "orden >= 1 AND origen IN ('USUARIO','BOT')")
public class InteraccionMensaje {
    public static final int ORIGEN_MAX = 10;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "interaccion_bot_id", nullable = false)
    private InteraccionBot interaccionBot;

    @Column(name = "orden", nullable = false)
    private Integer orden;

    @Column(name = "origen", nullable = false, length = ORIGEN_MAX)
    private String origen;

    @Column(name = "contenido", nullable = false, columnDefinition = "TEXT")
    private String contenido;

    @Column(name = "fecha_creacion", nullable = false, updatable = false)
    private OffsetDateTime fechaCreacion;

    @PrePersist
    protected void alCrear() {
        OffsetDateTime ahora = OffsetDateTime.now();
        this.fechaCreacion = ahora;
    }

    public Long getId() {
        return id;
    }

    public void setId(Long id) {
        this.id = id;
    }

    public InteraccionBot getInteraccionBot() {
        return interaccionBot;
    }

    public void setInteraccionBot(InteraccionBot interaccionBot) {
        this.interaccionBot = interaccionBot;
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
}
