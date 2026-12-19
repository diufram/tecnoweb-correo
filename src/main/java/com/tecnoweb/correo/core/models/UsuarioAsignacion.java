package com.tecnoweb.correo.core.models;

import jakarta.persistence.Column;
import jakarta.persistence.Embeddable;
import jakarta.persistence.EmbeddedId;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.MapsId;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.io.Serializable;
import java.time.OffsetDateTime;
import java.util.Objects;
import org.hibernate.annotations.Check;

@Entity
@Table(name = "usuario_asignacion")
@Check(constraints = "rol_participacion IN ('SOLICITANTE','TECNICO_ASIGNADO','APROBADOR')")
public class UsuarioAsignacion {
    public static final int ROL_PARTICIPACION_MAX = 30;

    @Embeddable
    public static class Clave implements Serializable {
        @Column(name = "asignacion_id")
        private Long asignacionId;

        @Column(name = "usuario_ci", length = 20)
        private String usuarioCi;

        public Clave() {
        }

        public Clave(Long asignacionId, String usuarioCi) {
            this.asignacionId = asignacionId;
            this.usuarioCi = usuarioCi;
        }

        public Long getAsignacionId() {
            return asignacionId;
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
            return Objects.equals(asignacionId, otra.asignacionId) && Objects.equals(usuarioCi, otra.usuarioCi);
        }

        @Override
        public int hashCode() {
            return Objects.hash(asignacionId, usuarioCi);
        }
    }

    @EmbeddedId
    private Clave id = new Clave();

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @MapsId("asignacionId")
    @JoinColumn(name = "asignacion_id")
    private Asignacion asignacion;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @MapsId("usuarioCi")
    @JoinColumn(name = "usuario_ci", columnDefinition = "VARCHAR(20)")
    private Usuario usuario;

    @Column(name = "rol_participacion", nullable = false, length = ROL_PARTICIPACION_MAX)
    private String rolParticipacion;

    @Column(name = "fecha_accion", nullable = false)
    private OffsetDateTime fechaAccion;

    @PrePersist
    protected void alCrear() {
        OffsetDateTime ahora = OffsetDateTime.now();
        if (this.fechaAccion == null) {
            this.fechaAccion = ahora;
        }
    }

    public Clave getId() {
        return id;
    }

    public Asignacion getAsignacion() {
        return asignacion;
    }

    public void setAsignacion(Asignacion asignacion) {
        this.asignacion = asignacion;
    }

    public Usuario getUsuario() {
        return usuario;
    }

    public void setUsuario(Usuario usuario) {
        this.usuario = usuario;
    }

    public String getRolParticipacion() {
        return rolParticipacion;
    }

    public void setRolParticipacion(String rolParticipacion) {
        this.rolParticipacion = rolParticipacion;
    }

    public OffsetDateTime getFechaAccion() {
        return fechaAccion;
    }

    public void setFechaAccion(OffsetDateTime fechaAccion) {
        this.fechaAccion = fechaAccion;
    }
}
