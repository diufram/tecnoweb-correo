package com.tecnoweb.correo.modules.tickets.repositories;

import com.tecnoweb.correo.shared.infra.db.HibernateUtil;
import com.tecnoweb.correo.shared.infra.db.models.Category;
import com.tecnoweb.correo.shared.infra.db.models.Priority;
import com.tecnoweb.correo.shared.infra.db.models.Ticket;
import com.tecnoweb.correo.shared.infra.db.models.User;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityTransaction;
import java.util.List;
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
