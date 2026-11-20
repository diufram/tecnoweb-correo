package com.tecnoweb.correo.modules.metrics.repositories;

import com.tecnoweb.correo.shared.infra.db.HibernateUtil;
import com.tecnoweb.correo.shared.infra.db.models.Ticket;
import com.tecnoweb.correo.shared.infra.db.models.User;
import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;
import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * Read-only queries feeding the indicators (CU7) and reports (CU8) over {@link Ticket}.
 */
public class TicketStatsRepository {

    private final Supplier<EntityManager> entityManagerSupplier;

    public TicketStatsRepository() {
        this(HibernateUtil::getEntityManager);
    }

    public TicketStatsRepository(Supplier<EntityManager> entityManagerSupplier) {
        this.entityManagerSupplier = entityManagerSupplier;
    }

    /**
     * Tickets created between {@code from} and {@code to} (both inclusive, both optional), with
     * priority, technician and categories loaded.
     */
    public List<Ticket> findCreatedWithin(LocalDate from, LocalDate to) {
        return executeRead(em -> {
            StringBuilder jpql = new StringBuilder(
                    "SELECT DISTINCT t FROM Ticket t "
                            + "LEFT JOIN FETCH t.priority "
                            + "LEFT JOIN FETCH t.assignedTechnician "
                            + "LEFT JOIN FETCH t.categories WHERE 1 = 1");
            if (from != null) {
                jpql.append(" AND t.createdAt >= :from");
            }
            if (to != null) {
                jpql.append(" AND t.createdAt < :to");
            }
            jpql.append(" ORDER BY t.id ASC");

            TypedQuery<Ticket> query = em.createQuery(jpql.toString(), Ticket.class);
            if (from != null) {
                query.setParameter("from", from.atStartOfDay());
            }
            if (to != null) {
                query.setParameter("to", to.plusDays(1).atStartOfDay());
            }
            return query.getResultList();
        });
    }

    public Optional<User> findActiveUserWithRole(String email) {
        return executeRead(em -> em.createQuery(
                        "SELECT u FROM User u LEFT JOIN FETCH u.role "
                                + "WHERE LOWER(u.email) = LOWER(:email) AND u.active = true",
                        User.class)
                .setParameter("email", email)
                .setMaxResults(1)
                .getResultStream()
                .findFirst());
    }

    private <T> T executeRead(Function<EntityManager, T> work) {
        EntityManager em = entityManagerSupplier.get();
        try {
            return work.apply(em);
        } finally {
            em.close();
        }
    }
}
