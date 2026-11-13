package com.tecnoweb.correo.shared.infra.db.models;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.JoinTable;
import jakarta.persistence.ManyToMany;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.OneToMany;
import jakarta.persistence.Table;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

@Entity
@Table(name = "usuario")
public class User extends BaseEntity {

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "rol_id", nullable = false)
    private Role role;

    @Column(name = "nombre", nullable = false, length = 100)
    private String name;

    @Column(name = "apellido", length = 100)
    private String lastName;

    @Column(name = "correo", nullable = false, unique = true, length = 150)
    private String email;

    @Column(name = "contrasenia", length = 255)
    private String password;

    @Column(name = "sesion", nullable = false)
    private Boolean session = Boolean.FALSE;

    @Column(name = "moodle_user_id")
    private Long moodleUserId;

    @Column(name = "activo", nullable = false)
    private Boolean active = Boolean.TRUE;

    @ManyToMany
    @JoinTable(name = "usuario_categoria", joinColumns = @JoinColumn(name = "usuario_id", nullable = false), inverseJoinColumns = @JoinColumn(name = "categoria_id", nullable = false))
    private Set<Category> categories = new LinkedHashSet<>();

    @ManyToMany
    @JoinTable(name = "usuario_prioridad", joinColumns = @JoinColumn(name = "usuario_id", nullable = false), inverseJoinColumns = @JoinColumn(name = "prioridad_id", nullable = false))
    private Set<Priority> priorities = new LinkedHashSet<>();

    @OneToMany(mappedBy = "requester")
    private List<Ticket> requestedTickets = new ArrayList<>();

    @OneToMany(mappedBy = "assignedTechnician")
    private List<Ticket> assignedTickets = new ArrayList<>();

    @OneToMany(mappedBy = "user")
    private List<TicketMessage> messages = new ArrayList<>();

    public User() {
    }

    public Role getRole() {
        return role;
    }

    public void setRole(Role role) {
        this.role = role;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getLastName() {
        return lastName;
    }

    public void setLastName(String lastName) {
        this.lastName = lastName;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = password;
    }

    public Boolean getSession() {
        return session;
    }

    public void setSession(Boolean session) {
        this.session = session;
    }

    public Long getMoodleUserId() {
        return moodleUserId;
    }

    public void setMoodleUserId(Long moodleUserId) {
        this.moodleUserId = moodleUserId;
    }

    public Boolean getActive() {
        return active;
    }

    public void setActive(Boolean active) {
        this.active = active;
    }

    public Set<Category> getCategories() {
        return categories;
    }

    public void setCategories(Set<Category> categories) {
        this.categories = categories;
    }

    public Set<Priority> getPriorities() {
        return priorities;
    }

    public void setPriorities(Set<Priority> priorities) {
        this.priorities = priorities;
    }

    public List<Ticket> getRequestedTickets() {
        return requestedTickets;
    }

    public void setRequestedTickets(List<Ticket> requestedTickets) {
        this.requestedTickets = requestedTickets;
    }

    public List<Ticket> getAssignedTickets() {
        return assignedTickets;
    }

    public void setAssignedTickets(List<Ticket> assignedTickets) {
        this.assignedTickets = assignedTickets;
    }

    public List<TicketMessage> getMessages() {
        return messages;
    }

    public void setMessages(List<TicketMessage> messages) {
        this.messages = messages;
    }
}
