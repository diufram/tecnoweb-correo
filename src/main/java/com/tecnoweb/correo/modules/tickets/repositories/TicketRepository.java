package com.tecnoweb.correo.modules.tickets.repositories;

import com.tecnoweb.correo.shared.infra.db.HibernateUtil;
import com.tecnoweb.correo.shared.infra.db.models.Category;
import com.tecnoweb.correo.shared.infra.db.models.Priority;
import com.tecnoweb.correo.shared.infra.db.models.Ticket;
import com.tecnoweb.correo.shared.infra.db.models.TicketMessage;
import com.tecnoweb.correo.shared.infra.db.models.User;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityTransaction;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * Persistence repository for {@link Ticket} entities mapped to table {@code ticket}.
 */
public class TicketRepository {

    private static final String CODE_PREFIX = "TCK-";

    private final Supplier<EntityManager> entityManagerSupplier;

    public TicketRepository() {
        this(HibernateUtil::getEntityManager);
    }

    public TicketRepository(Supplier<EntityManager> entityManagerSupplier) {
        this.entityManagerSupplier = entityManagerSupplier;
    }

    public List<Ticket> findAllWithDetails() {
        return executeRead(em -> {
            List<Ticket> tickets = em.createQuery(
                            "SELECT DISTINCT t FROM Ticket t "
                                    + "LEFT JOIN FETCH t.requester "
                                    + "LEFT JOIN FETCH t.assignedTechnician "
                                    + "LEFT JOIN FETCH t.priority "
                                    + "LEFT JOIN FETCH t.categories "
                                    + "ORDER BY t.id ASC",
                            Ticket.class)
                    .getResultList();
            tickets.forEach(t -> t.getCategories().size());
            return tickets;
        });
    }

    public Optional<Ticket> findByIdWithDetails(Long id) {
        if (id == null) {
            return Optional.empty();
        }
        return executeRead(em -> {
            Optional<Ticket> found = em.createQuery(
                            "SELECT DISTINCT t FROM Ticket t "
                                    + "LEFT JOIN FETCH t.requester "
                                    + "LEFT JOIN FETCH t.assignedTechnician "
                                    + "LEFT JOIN FETCH t.priority "
                                    + "LEFT JOIN FETCH t.categories "
                                    + "WHERE t.id = :id",
                            Ticket.class)
                    .setParameter("id", id)
                    .setMaxResults(1)
                    .getResultStream()
                    .findFirst();
            found.ifPresent(t -> t.getCategories().size());
            return found;
        });
    }

    public long countMessagesByTicketId(Long ticketId) {
        if (ticketId == null) {
            return 0L;
        }
        return executeRead(em -> {
            Long count = em.createQuery(
                            "SELECT COUNT(m) FROM TicketMessage m WHERE m.ticket.id = :ticketId",
                            Long.class)
                    .setParameter("ticketId", ticketId)
                    .getSingleResult();
            return count == null ? 0L : count;
        });
    }

    public List<TicketMessage> findMessagesPageByTicketId(Long ticketId, int page, int limit) {
        if (ticketId == null || page <= 0 || limit <= 0) {
            return List.of();
        }
        int offset = (page - 1) * limit;
        return executeRead(em -> {
            List<Long> pageIds = em.createQuery(
                            "SELECT m.id FROM TicketMessage m "
                                    + "WHERE m.ticket.id = :ticketId "
                                    + "ORDER BY m.createdAt DESC, m.id DESC",
                            Long.class)
                    .setParameter("ticketId", ticketId)
                    .setFirstResult(offset)
                    .setMaxResults(limit)
                    .getResultList();
            if (pageIds.isEmpty()) {
                return List.of();
            }
            List<TicketMessage> fetched = em.createQuery(
                            "SELECT DISTINCT m FROM TicketMessage m "
                                    + "LEFT JOIN FETCH m.user "
                                    + "LEFT JOIN FETCH m.attachments "
                                    + "WHERE m.id IN :ids",
                            TicketMessage.class)
                    .setParameter("ids", pageIds)
                    .getResultList();

            Map<Long, TicketMessage> byId = new LinkedHashMap<>();
            for (TicketMessage msg : fetched) {
                msg.getAttachments().size();
                byId.put(msg.getId(), msg);
            }
            return pageIds.stream()
                    .map(byId::get)
                    .filter(m -> m != null)
                    .toList();
        });
    }

    public int findNextCorrelative() {
        return executeRead(em -> {
            List<String> codes = em.createQuery(
                            "SELECT t.code FROM Ticket t WHERE t.code LIKE :prefix",
                            String.class)
                    .setParameter("prefix", CODE_PREFIX + "%")
                    .getResultList();

            int max = 0;
            for (String code : codes) {
                if (code == null || !code.startsWith(CODE_PREFIX)) {
                    continue;
                }
                String suffix = code.substring(CODE_PREFIX.length()).trim();
                try {
                    int number = Integer.parseInt(suffix);
                    if (number > max) {
                        max = number;
                    }
                } catch (NumberFormatException ignored) {
                    // Ignore non-numeric legacy codes when computing next correlative.
                }
            }
            return max + 1;
        });
    }

    public Optional<User> findUserById(Long id) {
        return executeRead(em -> em.createQuery(
                        "SELECT u FROM User u LEFT JOIN FETCH u.role WHERE u.id = :id",
                        User.class)
                .setParameter("id", id)
                .setMaxResults(1)
                .getResultStream()
                .findFirst());
    }

    public List<User> findActiveDirectorsWithCompetencies() {
        return executeRead(em -> {
            List<User> directors = em.createQuery(
                            "SELECT DISTINCT u FROM User u "
                                    + "LEFT JOIN FETCH u.role r "
                                    + "LEFT JOIN FETCH u.priorities "
                                    + "LEFT JOIN FETCH u.categories "
                                    + "WHERE u.active = true AND UPPER(r.name) = 'DIRECTOR' "
                                    + "ORDER BY u.id ASC",
                            User.class)
                    .getResultList();
            directors.forEach(d -> {
                d.getPriorities().size();
                d.getCategories().size();
            });
            return directors;
        });
    }

    public List<User> findActiveSupportUsersWithCompetencies() {
        return executeRead(em -> {
            List<User> supportUsers = em.createQuery(
                            "SELECT DISTINCT u FROM User u "
                                    + "LEFT JOIN FETCH u.role r "
                                    + "LEFT JOIN FETCH u.priorities "
                                    + "LEFT JOIN FETCH u.categories "
                                    + "WHERE u.active = true AND UPPER(r.name) IN ('DIRECTOR', 'TECNICO') "
                                    + "ORDER BY u.id ASC",
                            User.class)
                    .getResultList();
            supportUsers.forEach(u -> {
                u.getPriorities().size();
                u.getCategories().size();
            });
            return supportUsers;
        });
    }

    public Optional<Priority> findPriorityById(Long id) {
        return executeRead(em -> Optional.ofNullable(em.find(Priority.class, id)));
    }

    public List<Category> findCategoriesByIds(List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return List.of();
        }
        return executeRead(em -> em.createQuery(
                        "SELECT c FROM Category c WHERE c.id IN :ids ORDER BY c.id ASC",
                        Category.class)
                .setParameter("ids", ids)
                .getResultList());
    }

    public Ticket create(Ticket ticket) {
        return executeWrite(em -> {
            em.persist(ticket);
            em.flush();
            return ticket;
        });
    }

    public Optional<Ticket> updateEmailThread(Long ticketId, String emailThread) {
        return executeWrite(em -> {
            Ticket ticket = em.find(Ticket.class, ticketId);
            if (ticket == null) {
                return Optional.empty();
            }
            ticket.setEmailThread(emailThread);
            Ticket merged = em.merge(ticket);
            em.flush();
            return Optional.of(merged);
        });
    }

    public Ticket updateLifecycleState(Ticket ticket) {
        return executeWrite(em -> {
            Ticket managed = em.find(Ticket.class, ticket.getId());
            if (managed == null) {
                throw new IllegalArgumentException("Ticket not found with id: " + ticket.getId());
            }
            managed.setStatus(ticket.getStatus());
            managed.setRespondedAt(ticket.getRespondedAt());
            managed.setResolvedAt(ticket.getResolvedAt());
            managed.setClosedAt(ticket.getClosedAt());
            Ticket merged = em.merge(managed);
            em.flush();
            return merged;
        });
    }

    public Optional<Ticket> findByThreadOrMessageIds(List<String> messageIds) {
        if (messageIds == null || messageIds.isEmpty()) {
            return Optional.empty();
        }
        return executeRead(em -> {
            Optional<Ticket> byThread = em.createQuery(
                            "SELECT DISTINCT t FROM Ticket t "
                                    + "LEFT JOIN FETCH t.requester "
                                    + "LEFT JOIN FETCH t.assignedTechnician "
                                    + "WHERE t.emailThread IN :ids",
                            Ticket.class)
                    .setParameter("ids", messageIds)
                    .setMaxResults(1)
                    .getResultStream()
                    .findFirst();
            if (byThread.isPresent()) {
                return byThread;
            }
            return em.createQuery(
                            "SELECT DISTINCT m.ticket FROM TicketMessage m "
                                    + "LEFT JOIN FETCH m.ticket.requester "
                                    + "LEFT JOIN FETCH m.ticket.assignedTechnician "
                                    + "WHERE m.emailMessageId IN :ids",
                            Ticket.class)
                    .setParameter("ids", messageIds)
                    .setMaxResults(1)
                    .getResultStream()
                    .findFirst();
        });
    }

    public Optional<Ticket> findByCode(String code) {
        if (code == null || code.isBlank()) {
            return Optional.empty();
        }
        return executeRead(em -> em.createQuery(
                        "SELECT DISTINCT t FROM Ticket t "
                                + "LEFT JOIN FETCH t.requester "
                                + "LEFT JOIN FETCH t.assignedTechnician "
                                + "WHERE UPPER(t.code) = UPPER(:code)",
                        Ticket.class)
                .setParameter("code", code.trim())
                .setMaxResults(1)
                .getResultStream()
                .findFirst());
    }

    public boolean existsMessageByEmailMessageId(String emailMessageId) {
        if (emailMessageId == null || emailMessageId.isBlank()) {
            return false;
        }
        return executeRead(em -> {
            Long count = em.createQuery(
                            "SELECT COUNT(m) FROM TicketMessage m WHERE m.emailMessageId = :messageId",
                            Long.class)
                    .setParameter("messageId", emailMessageId.trim())
                    .getSingleResult();
            return count != null && count > 0L;
        });
    }

    public Optional<User> findActiveUserByEmail(String email) {
        if (email == null || email.isBlank()) {
            return Optional.empty();
        }
        return executeRead(em -> em.createQuery(
                        "SELECT u FROM User u LEFT JOIN FETCH u.role "
                                + "WHERE LOWER(u.email) = LOWER(:email) AND u.active = true",
                        User.class)
                .setParameter("email", email.trim())
                .setMaxResults(1)
                .getResultStream()
                .findFirst());
    }

    public TicketMessage saveReply(Ticket ticket, TicketMessage message) {
        return executeWrite(em -> {
            Ticket managedTicket = em.find(Ticket.class, ticket.getId());
            if (managedTicket == null) {
                throw new IllegalArgumentException("Ticket not found with id: " + ticket.getId());
            }
            managedTicket.setStatus(ticket.getStatus());
            managedTicket.setRespondedAt(ticket.getRespondedAt());
            managedTicket.setResolvedAt(ticket.getResolvedAt());
            managedTicket.setClosedAt(ticket.getClosedAt());
            em.merge(managedTicket);

            message.setTicket(managedTicket);
            em.persist(message);
            em.flush();
            return message;
        });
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
