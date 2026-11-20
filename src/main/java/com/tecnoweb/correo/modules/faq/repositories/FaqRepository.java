package com.tecnoweb.correo.modules.faq.repositories;

import com.tecnoweb.correo.shared.infra.db.HibernateUtil;
import com.tecnoweb.correo.shared.infra.db.models.Faq;
import com.tecnoweb.correo.shared.infra.db.models.User;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityTransaction;
import jakarta.persistence.TypedQuery;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * Persistence repository for {@link Faq} entities mapped to table {@code faq}.
 */
public class FaqRepository {

    private final Supplier<EntityManager> entityManagerSupplier;

    public FaqRepository() {
        this(HibernateUtil::getEntityManager);
    }

    public FaqRepository(Supplier<EntityManager> entityManagerSupplier) {
        this.entityManagerSupplier = entityManagerSupplier;
    }

    public List<Faq> findAll(Boolean activeFilter) {
        return executeRead(em -> {
            StringBuilder jpql = new StringBuilder("SELECT f FROM Faq f");
            if (activeFilter != null) {
                jpql.append(" WHERE f.active = :active");
            }
            jpql.append(" ORDER BY f.id ASC");

            TypedQuery<Faq> query = em.createQuery(jpql.toString(), Faq.class);
            if (activeFilter != null) {
                query.setParameter("active", activeFilter);
            }
            return query.getResultList();
        });
    }

    public Optional<Faq> findById(Long id) {
        return executeRead(em -> Optional.ofNullable(em.find(Faq.class, id)));
    }

    public Optional<Faq> findByQuestionIgnoreCase(String question) {
        return executeRead(em -> em.createQuery(
                        "SELECT f FROM Faq f WHERE LOWER(f.question) = LOWER(:question)",
                        Faq.class)
                .setParameter("question", question)
                .setMaxResults(1)
                .getResultStream()
                .findFirst());
    }

    /**
     * Active user with the given email whose role is internal (allowed to manage FAQs).
     */
    public Optional<User> findInternalUserByEmail(String email) {
        return executeRead(em -> em.createQuery(
                        "SELECT u FROM User u WHERE LOWER(u.email) = LOWER(:email) "
                                + "AND u.active = true AND u.role.internal = true",
                        User.class)
                .setParameter("email", email)
                .setMaxResults(1)
                .getResultStream()
                .findFirst());
    }

    public Faq create(Faq faq) {
        return executeWrite(em -> {
            em.persist(faq);
            em.flush();
            return faq;
        });
    }

    public Faq update(Faq faq) {
        return executeWrite(em -> {
            Faq merged = em.merge(faq);
            em.flush();
            return merged;
        });
    }

    public Optional<Faq> deactivate(Long id) {
        return executeWrite(em -> {
            Faq faq = em.find(Faq.class, id);
            if (faq == null) {
                return Optional.empty();
            }
            faq.setActive(Boolean.FALSE);
            Faq merged = em.merge(faq);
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
