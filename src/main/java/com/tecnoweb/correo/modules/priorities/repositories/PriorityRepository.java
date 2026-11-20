package com.tecnoweb.correo.modules.priorities.repositories;

import com.tecnoweb.correo.shared.infra.db.HibernateUtil;
import com.tecnoweb.correo.shared.infra.db.models.Priority;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityTransaction;
import jakarta.persistence.TypedQuery;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;
import java.util.function.Supplier;

public class PriorityRepository {

    private final Supplier<EntityManager> entityManagerSupplier;

    public PriorityRepository() {
        this(HibernateUtil::getEntityManager);
    }

    public PriorityRepository(Supplier<EntityManager> entityManagerSupplier) {
        this.entityManagerSupplier = entityManagerSupplier;
    }

    public List<Priority> findAll(Boolean activeFilter) {
        return executeRead(em -> {
            StringBuilder jpql = new StringBuilder("SELECT p FROM Priority p");
            if (activeFilter != null) {
                jpql.append(" WHERE p.active = :active");
            }
            jpql.append(" ORDER BY p.weightLevel ASC, p.id ASC");

            TypedQuery<Priority> query = em.createQuery(jpql.toString(), Priority.class);
            if (activeFilter != null) {
                query.setParameter("active", activeFilter);
            }
            return query.getResultList();
        });
    }

    public Optional<Priority> findById(Long id) {
        return executeRead(em -> Optional.ofNullable(em.find(Priority.class, id)));
    }

    public List<Priority> findByIds(List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return List.of();
        }
        return executeRead(em -> em.createQuery(
                        "SELECT p FROM Priority p WHERE p.id IN :ids ORDER BY p.weightLevel ASC, p.id ASC",
                        Priority.class)
                .setParameter("ids", ids)
                .getResultList());
    }

    public Optional<Priority> findByCodeIgnoreCase(String code) {
        return executeRead(em -> em.createQuery(
                        "SELECT p FROM Priority p WHERE LOWER(p.code) = LOWER(:code)",
                        Priority.class)
                .setParameter("code", code)
                .setMaxResults(1)
                .getResultStream()
                .findFirst());
    }

    public Priority create(Priority priority) {
        return executeWrite(em -> {
            em.persist(priority);
            em.flush();
            return priority;
        });
    }

    public Priority update(Priority priority) {
        return executeWrite(em -> {
            Priority merged = em.merge(priority);
            em.flush();
            return merged;
        });
    }

    public Optional<Priority> deactivate(Long id) {
        return executeWrite(em -> {
            Priority priority = em.find(Priority.class, id);
            if (priority == null) {
                return Optional.empty();
            }
            priority.setActive(Boolean.FALSE);
            Priority merged = em.merge(priority);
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
