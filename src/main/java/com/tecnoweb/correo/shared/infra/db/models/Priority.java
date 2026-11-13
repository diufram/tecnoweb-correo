package com.tecnoweb.correo.shared.infra.db.models;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

@Entity
@Table(name = "prioridad")
public class Priority extends BaseEntity {

    @Column(name = "nombre", nullable = false, length = 50)
    private String name;

    @Column(name = "codigo", nullable = false, unique = true, length = 20)
    private String code;

    @Column(name = "peso_nivel", nullable = false)
    private Integer weightLevel;

    @Column(name = "sla_horas_resolucion", nullable = false)
    private Integer slaResolutionHours;

    @Column(name = "activo", nullable = false)
    private Boolean active = Boolean.TRUE;

    @ManyToMany(mappedBy = "priorities")
    private Set<User> users = new LinkedHashSet<>();

    @OneToMany(mappedBy = "priority")
    private List<Ticket> tickets = new ArrayList<>();

    public Priority() {
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getCode() {
        return code;
    }

    public void setCode(String code) {
        this.code = code;
    }

    public Integer getWeightLevel() {
        return weightLevel;
    }

    public void setWeightLevel(Integer weightLevel) {
        this.weightLevel = weightLevel;
    }

    public Integer getSlaResolutionHours() {
        return slaResolutionHours;
    }

    public void setSlaResolutionHours(Integer slaResolutionHours) {
        this.slaResolutionHours = slaResolutionHours;
    }

    public Boolean getActive() {
        return active;
    }

    public void setActive(Boolean active) {
        this.active = active;
    }

    public Set<User> getUsers() {
        return users;
    }

    public void setUsers(Set<User> users) {
        this.users = users;
    }

    public List<Ticket> getTickets() {
        return tickets;
    }

    public void setTickets(List<Ticket> tickets) {
        this.tickets = tickets;
    }
}
