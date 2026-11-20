package com.tecnoweb.correo.modules.assignments.repositories;

import com.tecnoweb.correo.shared.infra.db.HibernateUtil;
import com.tecnoweb.correo.shared.infra.db.models.Assignment;
import com.tecnoweb.correo.shared.infra.db.models.Notification;
import com.tecnoweb.correo.shared.infra.db.models.Ticket;
import com.tecnoweb.correo.shared.infra.db.models.User;
import com.tecnoweb.correo.shared.infra.db.models.UserAssignment;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityTransaction;
import jakarta.persistence.TypedQuery;
import java.time.LocalDateTime;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * Persistence repository for {@link Assignment} ({@code asignacion}),
 * {@link UserAssignment} ({@code usuario_asignacion}), and related {@link Notification} records.
 */
public class AssignmentRepository {

    private final Supplier<EntityManager> entityManagerSupplier;

    public AssignmentRepository() {
        this(HibernateUtil::getEntityManager);
    }

    public AssignmentRepository(Supplier<EntityManager> entityManagerSupplier) {
        this.entityManagerSupplier = entityManagerSupplier;
    }

    public boolean existsPendingByTicketId(Long ticketId) {
        if (ticketId == null) {
            return false;
        }
        return executeRead(em -> {
            Long count = em.createQuery(
                            "SELECT COUNT(a) FROM Assignment a WHERE a.ticket.id = :ticketId AND a.status = 'PENDIENTE'",
                            Long.class)
                    .setParameter("ticketId", ticketId)
                    .getSingleResult();
            return count != null && count > 0L;
        });
    }

    public Optional<Assignment> findByIdWithDetails(Long id) {
        if (id == null) {
            return Optional.empty();
        }
        return executeRead(em -> {
            Optional<Assignment> found = em.createQuery(
                            "SELECT DISTINCT a FROM Assignment a "
                                    + "LEFT JOIN FETCH a.ticket t "
                                    + "LEFT JOIN FETCH t.assignedTechnician "
                                    + "LEFT JOIN FETCH a.participants p "
                                    + "LEFT JOIN FETCH p.user u "
                                    + "LEFT JOIN FETCH u.role "
                                    + "WHERE a.id = :id",
                            Assignment.class)
                    .setParameter("id", id)
                    .setMaxResults(1)
                    .getResultStream()
                    .findFirst();
            found.ifPresent(this::initializeRelations);
            return found;
        });
    }

    public List<Assignment> findAllWithDetails(String statusFilter, Long ticketIdFilter, Long participantUserIdFilter) {
        return executeRead(em -> {
            StringBuilder jpql = new StringBuilder(
                    "SELECT DISTINCT a FROM Assignment a "
                            + "LEFT JOIN FETCH a.ticket t "
                            + "LEFT JOIN FETCH t.assignedTechnician "
                            + "LEFT JOIN FETCH a.participants p "
                            + "LEFT JOIN FETCH p.user u "
                            + "LEFT JOIN FETCH u.role "
                            + "WHERE 1 = 1");

            if (statusFilter != null && !statusFilter.isBlank()) {
                jpql.append(" AND UPPER(a.status) = UPPER(:status)");
            }
            if (ticketIdFilter != null) {
                jpql.append(" AND t.id = :ticketId");
            }
            if (participantUserIdFilter != null) {
                jpql.append(" AND EXISTS (SELECT 1 FROM UserAssignment ua WHERE ua.assignment = a AND ua.user.id = :participantUserId)");
            }
            jpql.append(" ORDER BY a.createdAt DESC, a.id DESC");

            TypedQuery<Assignment> query = em.createQuery(jpql.toString(), Assignment.class);
            if (statusFilter != null && !statusFilter.isBlank()) {
                query.setParameter("status", statusFilter.trim());
            }
            if (ticketIdFilter != null) {
                query.setParameter("ticketId", ticketIdFilter);
            }
            if (participantUserIdFilter != null) {
                query.setParameter("participantUserId", participantUserIdFilter);
            }

            List<Assignment> results = query.getResultList();
            results.forEach(this::initializeRelations);
            return results;
        });
    }

    public List<User> findActiveDirectors() {
        return executeRead(em -> em.createQuery(
                        "SELECT DISTINCT u FROM User u "
                                + "LEFT JOIN FETCH u.role r "
                                + "WHERE u.active = true AND UPPER(r.name) = 'DIRECTOR' "
                                + "ORDER BY u.id ASC",
                        User.class)
                .getResultList());
    }

    public Assignment createRequest(Assignment assignment, List<Notification> notifications) {
        return executeWrite(em -> {
            Ticket managedTicket = em.getReference(Ticket.class, assignment.getTicket().getId());
            assignment.setTicket(managedTicket);
            for (UserAssignment participant : assignment.getParticipants()) {
                participant.setAssignment(assignment);
                participant.setUser(em.getReference(User.class, participant.getUser().getId()));
            }
            em.persist(assignment);
            persistNotifications(em, notifications, managedTicket);
            em.flush();
            return assignment;
        });
    }

    public Assignment createDirectAssignment(
            Long ticketId,
            Long newTechnicianId,
            Assignment assignment,
            List<Notification> notifications) {
        return executeWrite(em -> {
            Ticket managedTicket = em.find(Ticket.class, ticketId);
            if (managedTicket == null) {
                throw new IllegalArgumentException("Ticket not found with id: " + ticketId);
            }
            User managedTechnician = em.find(User.class, newTechnicianId);
            if (managedTechnician == null) {
                throw new IllegalArgumentException("Technician not found with id: " + newTechnicianId);
            }
            managedTicket.setAssignedTechnician(managedTechnician);
            em.merge(managedTicket);

            assignment.setTicket(managedTicket);
            for (UserAssignment participant : assignment.getParticipants()) {
                participant.setAssignment(assignment);
                participant.setUser(em.getReference(User.class, participant.getUser().getId()));
            }
            em.persist(assignment);
            persistNotifications(em, notifications, managedTicket);
            em.flush();
            return assignment;
        });
    }

    public Assignment resolveRequest(
            Long assignmentId,
            boolean approved,
            String resolutionReason,
            Long approverUserId,
            Long targetTechnicianId,
            LocalDateTime resolvedAt,
            List<Notification> notifications) {
        return executeWrite(em -> {
            Assignment managed = em.find(Assignment.class, assignmentId);
            if (managed == null) {
                throw new IllegalArgumentException("Assignment request not found with id: " + assignmentId);
            }
            managed.setStatus(approved ? "APROBADA" : "RECHAZADA");
            managed.setResolutionReason(resolutionReason);
            managed.setResolvedAt(resolvedAt);

            User managedApprover = em.getReference(User.class, approverUserId);
            UserAssignment approverParticipant = new UserAssignment();
            approverParticipant.setAssignment(managed);
            approverParticipant.setUser(managedApprover);
            approverParticipant.setParticipationRole("APROBADOR");
            approverParticipant.setActionAt(resolvedAt);
            managed.getParticipants().add(approverParticipant);

            Ticket managedTicket = managed.getTicket();
            if (approved && targetTechnicianId != null) {
                User managedTargetTech = em.find(User.class, targetTechnicianId);
                if (managedTargetTech == null) {
                    throw new IllegalArgumentException("Proposed technician not found with id: " + targetTechnicianId);
                }
                managedTicket.setAssignedTechnician(managedTargetTech);
                em.merge(managedTicket);
            }

            em.merge(managed);
            persistNotifications(em, notifications, managedTicket);
            em.flush();
            return managed;
        });
    }

    private void persistNotifications(EntityManager em, List<Notification> notifications, Ticket managedTicket) {
        if (notifications == null || notifications.isEmpty()) {
            return;
        }
        for (Notification notification : notifications) {
            notification.setUser(em.getReference(User.class, notification.getUser().getId()));
            if (notification.getTicket() != null) {
                notification.setTicket(managedTicket);
            }
            em.persist(notification);
        }
    }

    private void initializeRelations(Assignment assignment) {
        if (assignment == null) {
            return;
        }
        if (assignment.getTicket() != null) {
            assignment.getTicket().getCode();
        }
        if (assignment.getParticipants() != null) {
            assignment.getParticipants().forEach(p -> {
                if (p.getUser() != null) {
                    p.getUser().getEmail();
                }
            });
        }
    }

    private <T> T executeRead(Function<EntityManager, T> work) {
        EntityManager em = entityManagerSupplier.get();
        try {
            return work.apply(em);
        } finally {
            em.close();
        }
    }

    private <T> T executeWrite(Function<EntityManager, T> work) {
        EntityManager em = entityManagerSupplier.get();
        EntityTransaction tx = em.getTransaction();
        try {
            tx.begin();
            T result = work.apply(em);
            tx.commit();
            return result;
        } catch (RuntimeException ex) {
            if (tx.isActive()) {
                tx.rollback();
            }
            throw ex;
        } finally {
            em.close();
        }
    }
}
