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
import org.hibernate.annotations.Check;

@Entity
@Table(name = "ticket_mensaje")
@Check(constraints = "(tipo_emisor = 'SOPORTE' AND canal_origen = 'WEB') OR (tipo_emisor = 'CLIENTE' AND canal_origen = 'EMAIL')")
public class TicketMensaje {
    public static final int TIPO_EMISOR_MAX = 20;
    public static final int CANAL_ORIGEN_MAX = 20;
    public static final int REMITENTE_CORREO_MAX = 150;
    public static final int REMITENTE_NOMBRE_MAX = 150;

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "ticket_codigo", nullable = false)
    private Ticket ticket;

    @ManyToOne(fetch = FetchType.LAZY, optional = true)
    @JoinColumn(name = "usuario_ci", nullable = true)
    private Usuario usuario;

    @Column(name = "tipo_emisor", nullable = false, length = TIPO_EMISOR_MAX)
    private String tipoEmisor;

    @Column(name = "canal_origen", nullable = false, length = CANAL_ORIGEN_MAX)
    private String canalOrigen;

    @Column(name = "remitente_correo", nullable = false, length = REMITENTE_CORREO_MAX)
    private String remitenteCorreo;

    @Column(name = "remitente_nombre", length = REMITENTE_NOMBRE_MAX)
    private String remitenteNombre;

    @Column(name = "cuerpo_mensaje", nullable = false, columnDefinition = "TEXT")
    private String cuerpoMensaje;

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

    public Ticket getTicket() {
        return ticket;
    }

    public void setTicket(Ticket ticket) {
        this.ticket = ticket;
    }

    public Usuario getUsuario() {
        return usuario;
    }

    public void setUsuario(Usuario usuario) {
        this.usuario = usuario;
    }

    public String getTipoEmisor() {
        return tipoEmisor;
    }

    public void setTipoEmisor(String tipoEmisor) {
        this.tipoEmisor = tipoEmisor;
    }

    public String getCanalOrigen() {
        return canalOrigen;
    }

    public void setCanalOrigen(String canalOrigen) {
        this.canalOrigen = canalOrigen;
    }

    public String getRemitenteCorreo() {
        return remitenteCorreo;
    }

    public void setRemitenteCorreo(String remitenteCorreo) {
        this.remitenteCorreo = remitenteCorreo;
    }

    public String getRemitenteNombre() {
        return remitenteNombre;
    }

    public void setRemitenteNombre(String remitenteNombre) {
        this.remitenteNombre = remitenteNombre;
    }

    public String getCuerpoMensaje() {
        return cuerpoMensaje;
    }

    public void setCuerpoMensaje(String cuerpoMensaje) {
        this.cuerpoMensaje = cuerpoMensaje;
    }

    public OffsetDateTime getFechaCreacion() {
        return fechaCreacion;
    }
}
