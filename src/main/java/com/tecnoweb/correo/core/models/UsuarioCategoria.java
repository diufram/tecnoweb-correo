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

@Entity
@Table(name = "usuario_categoria")
public class UsuarioCategoria {
    @Embeddable
    public static class Clave implements Serializable {
        @Column(name = "usuario_ci", length = 20)
        private String usuarioCi;

        @Column(name = "categoria_id")
        private Long categoriaId;

        public Clave() {
        }

        public Clave(String usuarioCi, Long categoriaId) {
            this.usuarioCi = usuarioCi;
            this.categoriaId = categoriaId;
        }

        public String getUsuarioCi() {
            return usuarioCi;
        }

        public Long getCategoriaId() {
            return categoriaId;
        }

        @Override
        public boolean equals(Object objeto) {
            if (this == objeto) {
                return true;
            }
            if (!(objeto instanceof Clave otra)) {
                return false;
            }
            return Objects.equals(usuarioCi, otra.usuarioCi) && Objects.equals(categoriaId, otra.categoriaId);
        }

        @Override
        public int hashCode() {
            return Objects.hash(usuarioCi, categoriaId);
        }
    }

    @EmbeddedId
    private Clave id = new Clave();

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @MapsId("usuarioCi")
    @JoinColumn(name = "usuario_ci", columnDefinition = "VARCHAR(20)")
    private Usuario usuario;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @MapsId("categoriaId")
    @JoinColumn(name = "categoria_id")
    private Categoria categoria;

    @Column(name = "asignado_en", nullable = false)
    private OffsetDateTime asignadoEn;

    @PrePersist
    protected void alCrear() {
        OffsetDateTime ahora = OffsetDateTime.now();
        if (this.asignadoEn == null) {
            this.asignadoEn = ahora;
        }
    }

    public Clave getId() {
        return id;
    }

    public Usuario getUsuario() {
        return usuario;
    }

    public void setUsuario(Usuario usuario) {
        this.usuario = usuario;
    }

    public Categoria getCategoria() {
        return categoria;
    }

    public void setCategoria(Categoria categoria) {
        this.categoria = categoria;
    }

    public OffsetDateTime getAsignadoEn() {
        return asignadoEn;
    }

    public void setAsignadoEn(OffsetDateTime asignadoEn) {
        this.asignadoEn = asignadoEn;
    }
}
