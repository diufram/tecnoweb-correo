package com.tecnoweb.correo.modules.tickets.dto;

import java.util.List;

/**
 * Input DTO for creating a new support ticket via {@code TicketService}.
 */
public class CreateTicketDTO {

    private Long solicitanteId;
    private Long tecnicoAsignadoId;
    private Long prioridadId;
    private List<Long> categoriaIds;
    private String asunto;
    private String descripcion;
    private Long conversacionId;

    public CreateTicketDTO() {
    }

    public CreateTicketDTO(
            Long solicitanteId,
            Long tecnicoAsignadoId,
            Long prioridadId,
            List<Long> categoriaIds,
            String asunto,
            String descripcion) {
        this.solicitanteId = solicitanteId;
        this.tecnicoAsignadoId = tecnicoAsignadoId;
        this.prioridadId = prioridadId;
        this.categoriaIds = categoriaIds;
        this.asunto = asunto;
        this.descripcion = descripcion;
    }

    public Long getSolicitanteId() {
        return solicitanteId;
    }

    public void setSolicitanteId(Long solicitanteId) {
        this.solicitanteId = solicitanteId;
    }

    public Long getTecnicoAsignadoId() {
        return tecnicoAsignadoId;
    }

    public void setTecnicoAsignadoId(Long tecnicoAsignadoId) {
        this.tecnicoAsignadoId = tecnicoAsignadoId;
    }

    public Long getPrioridadId() {
        return prioridadId;
    }

    public void setPrioridadId(Long prioridadId) {
        this.prioridadId = prioridadId;
    }

    public List<Long> getCategoriaIds() {
        return categoriaIds;
    }

    public void setCategoriaIds(List<Long> categoriaIds) {
        this.categoriaIds = categoriaIds;
    }

    public String getAsunto() {
        return asunto;
    }

    public void setAsunto(String asunto) {
        this.asunto = asunto;
    }

    public String getDescripcion() {
        return descripcion;
    }

    public void setDescripcion(String descripcion) {
        this.descripcion = descripcion;
    }

    public Long getConversacionId() {
        return conversacionId;
    }

    public void setConversacionId(Long conversacionId) {
        this.conversacionId = conversacionId;
    }
}
