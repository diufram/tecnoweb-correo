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
import java.util.Objects;

@Entity
@Table(name = "ticket_categoria")
public class TicketCategoria {
    @Embeddable
    public static class Clave implements Serializable {
        @Column(name = "ticket_codigo", length = 20)
        private String ticketCodigo;

        @Column(name = "categoria_id")
        private Long categoriaId;

        public Clave() {
        }

        public Clave(String ticketCodigo, Long categoriaId) {
            this.ticketCodigo = ticketCodigo;
            this.categoriaId = categoriaId;
        }

        public String getTicketCodigo() {
            return ticketCodigo;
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
            return Objects.equals(ticketCodigo, otra.ticketCodigo) && Objects.equals(categoriaId, otra.categoriaId);
        }

        @Override
        public int hashCode() {
            return Objects.hash(ticketCodigo, categoriaId);
        }
    }

    @EmbeddedId
    private Clave id = new Clave();

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @MapsId("ticketCodigo")
    @JoinColumn(name = "ticket_codigo", columnDefinition = "VARCHAR(20)")
    private Ticket ticket;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @MapsId("categoriaId")
    @JoinColumn(name = "categoria_id")
    private Categoria categoria;

    public Clave getId() {
        return id;
    }

    public Ticket getTicket() {
        return ticket;
    }

    public void setTicket(Ticket ticket) {
        this.ticket = ticket;
    }

    public Categoria getCategoria() {
        return categoria;
    }

    public void setCategoria(Categoria categoria) {
        this.categoria = categoria;
    }
}
