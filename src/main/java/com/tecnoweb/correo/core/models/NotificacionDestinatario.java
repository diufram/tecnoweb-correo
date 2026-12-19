package com.tecnoweb.correo.core.models;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.MapsId;
import jakarta.persistence.Table;
import java.io.Serializable;
import java.time.OffsetDateTime;
import java.util.Objects;
import org.hibernate.annotations.ColumnDefault;

@Entity
@Table(name = "notificacion_destinatario")
public class NotificacionDestinatario {
    @Embeddable
    public static class Clave implements Serializable {
        @Column(name = "notificacion_id")
        private Long notificacionId;

        @Column(name = "usuario_ci", length = 20)
        private String usuarioCi;

        public Clave() {
        }

        public Clave(Long notificacionId, String usuarioCi) {
            this.notificacionId = notificacionId;
            this.usuarioCi = usuarioCi;
        }

        public Long getNotificacionId() {
            return notificacionId;
        }

        public String getUsuarioCi() {
            return usuarioCi;
        }

        @Override
        public boolean equals(Object objeto) {
            if (this == objeto) {
                return true;
            }
            if (!(objeto instanceof Clave otra)) {
                return false;
            }
            return Objects.equals(notificacionId, otra.notificacionId) && Objects.equals(usuarioCi, otra.usuarioCi);
        }

        @Override
        public int hashCode() {
            return Objects.hash(notificacionId, usuarioCi);
        }
    }

    @EmbeddedId
    private Clave id = new Clave();

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @MapsId("notificacionId")
    @JoinColumn(name = "notificacion_id")
    private Notificacion notificacion;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @MapsId("usuarioCi")
    @JoinColumn(name = "usuario_ci", columnDefinition = "VARCHAR(20)")
    private Usuario usuario;

    @ColumnDefault("false")
    @Column(name = "leida", nullable = false)
    private boolean leida = false;

    @Column(name = "fecha_leida")
    private OffsetDateTime fechaLeida;

    public Clave getId() {
        return id;
    }

    public Notificacion getNotificacion() {
        return notificacion;
    }

    public void setNotificacion(Notificacion notificacion) {
        this.notificacion = notificacion;
    }

    public Usuario getUsuario() {
        return usuario;
    }

    public void setUsuario(Usuario usuario) {
        this.usuario = usuario;
    }

    public boolean isLeida() {
        return leida;
    }

    public void setLeida(boolean leida) {
        this.leida = leida;
    }

    public OffsetDateTime getFechaLeida() {
        return fechaLeida;
    }

    public void setFechaLeida(OffsetDateTime fechaLeida) {
        this.fechaLeida = fechaLeida;
    }
}
