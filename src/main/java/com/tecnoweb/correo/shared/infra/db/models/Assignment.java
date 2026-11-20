package com.tecnoweb.correo.shared.infra.db.models;

import jakarta.persistence.CascadeType;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "asignacion")
public class Assignment {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "ticket_id", nullable = false)
    private Ticket ticket;

    @Column(name = "estado", nullable = false, length = 20)
    private String status = "PENDIENTE";

    @Column(name = "tipo_origen", nullable = false, length = 30)
    private String originType;

    @Column(name = "motivo_solicitud", columnDefinition = "TEXT")
    private String requestReason;

    @Column(name = "motivo_resolucion", columnDefinition = "TEXT")
    private String resolutionReason;

    @Column(
            name = "fecha_creacion",
            nullable = false,
            updatable = false,
            columnDefinition = "TIMESTAMP DEFAULT CURRENT_TIMESTAMP"
    )
    private LocalDateTime createdAt;

    @Column(name = "fecha_resolucion", columnDefinition = "TIMESTAMP")
    private LocalDateTime resolvedAt;

    @OneToMany(mappedBy = "assignment", cascade = CascadeType.ALL, orphanRemoval = true)
    private List<UserAssignment> participants = new ArrayList<>();

    public Assignment() {
    }

    @PrePersist
    protected void onCreate() {
        if (this.createdAt == null) {
            this.createdAt = LocalDateTime.now();
        }
        if (this.status == null || this.status.isBlank()) {
            this.status = "PENDIENTE";
        }
    }

    public void addParticipant(User user, String participationRole, LocalDateTime actionAt) {
        UserAssignment participant = new UserAssignment();
        participant.setAssignment(this);
        participant.setUser(user);
        participant.setParticipationRole(participationRole);
        participant.setActionAt(actionAt == null ? LocalDateTime.now() : actionAt);
        this.participants.add(participant);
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

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public String getOriginType() {
        return originType;
    }

    public void setOriginType(String originType) {
        this.originType = originType;
    }

    public String getRequestReason() {
        return requestReason;
    }

    public void setRequestReason(String requestReason) {
        this.requestReason = requestReason;
    }

    public String getResolutionReason() {
        return resolutionReason;
    }

    public void setResolutionReason(String resolutionReason) {
        this.resolutionReason = resolutionReason;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public void setCreatedAt(LocalDateTime createdAt) {
        this.createdAt = createdAt;
    }

    public LocalDateTime getResolvedAt() {
        return resolvedAt;
    }

    public void setResolvedAt(LocalDateTime resolvedAt) {
        this.resolvedAt = resolvedAt;
    }

    public List<UserAssignment> getParticipants() {
        return participants;
    }

    public void setParticipants(List<UserAssignment> participants) {
        this.participants = participants;
    }
}
