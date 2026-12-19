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
import java.time.OffsetDateTime;

@Entity
@Table(name = "ticket_adjuntos")
public class TicketAdjuntos {
    public static final int NOMBRE_ORIGINAL_MAX = 255;
    public static final int EXTENSION_MAX = 20;
    public static final int NOMBRE_ALMACENADO_MAX = 255;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ticket_mensaje_id", nullable = false)
    private TicketMensaje ticketMensaje;

    @Column(name = "nombre_original", nullable = false, length = NOMBRE_ORIGINAL_MAX)
    private String nombreOriginal;

    @Column(name = "extension", nullable = false, length = EXTENSION_MAX)
    private String extension;

    @Column(name = "nombre_almacenado", nullable = false, unique = true, length = NOMBRE_ALMACENADO_MAX)
    private String nombreAlmacenado;

    @Column(name = "ruta_almacenado", nullable = false, columnDefinition = "TEXT")
    private String rutaAlmacenado;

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

    public TicketMensaje getTicketMensaje() {
        return ticketMensaje;
    }

    public void setTicketMensaje(TicketMensaje ticketMensaje) {
        this.ticketMensaje = ticketMensaje;
    }

    public String getNombreOriginal() {
        return nombreOriginal;
    }

    public void setNombreOriginal(String nombreOriginal) {
        this.nombreOriginal = nombreOriginal;
    }

    public String getExtension() {
        return extension;
    }

    public void setExtension(String extension) {
        this.extension = extension;
    }

    public String getNombreAlmacenado() {
        return nombreAlmacenado;
    }

    public void setNombreAlmacenado(String nombreAlmacenado) {
        this.nombreAlmacenado = nombreAlmacenado;
    }

    public String getRutaAlmacenado() {
        return rutaAlmacenado;
    }

    public void setRutaAlmacenado(String rutaAlmacenado) {
        this.rutaAlmacenado = rutaAlmacenado;
    }

    public OffsetDateTime getFechaCreacion() {
        return fechaCreacion;
    }
}
