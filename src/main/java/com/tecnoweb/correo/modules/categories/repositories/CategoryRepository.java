package com.tecnoweb.correo.modules.categories.repositories;

import com.tecnoweb.correo.shared.infra.db.HibernateUtil;
import com.tecnoweb.correo.shared.infra.db.models.Category;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityTransaction;
import jakarta.persistence.TypedQuery;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;
import java.util.function.Supplier;

public class CategoryRepository {

    private final Supplier<EntityManager> entityManagerSupplier;

    public CategoryRepository() {
        this(HibernateUtil::getEntityManager);
    }

    public CategoryRepository(Supplier<EntityManager> entityManagerSupplier) {
        this.entityManagerSupplier = entityManagerSupplier;
    }

    public List<Category> findAll(Boolean activeFilter) {
        return executeRead(em -> {
            StringBuilder jpql = new StringBuilder("SELECT c FROM Category c");
            if (activeFilter != null) {
                jpql.append(" WHERE c.active = :active");
            }
            jpql.append(" ORDER BY c.id ASC");

            TypedQuery<Category> query = em.createQuery(jpql.toString(), Category.class);
            if (activeFilter != null) {
                query.setParameter("active", activeFilter);
            }
            return query.getResultList();
        });
    }

    public Optional<Category> findById(Long id) {
        return executeRead(em -> Optional.ofNullable(em.find(Category.class, id)));
    }

    public List<Category> findByIds(List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return List.of();
        }
        return executeRead(em -> em.createQuery(
                        "SELECT c FROM Category c WHERE c.id IN :ids ORDER BY c.id ASC",
                        Category.class)
                .setParameter("ids", ids)
                .getResultList());
    }

    public Optional<Category> findByNameIgnoreCase(String name) {
        return executeRead(em -> em.createQuery(
                        "SELECT c FROM Category c WHERE LOWER(c.name) = LOWER(:name)",
                        Category.class)
                .setParameter("name", name)
                .setMaxResults(1)
                .getResultStream()
                .findFirst());
    }

    public Category create(Category category) {
        return executeWrite(em -> {
            em.persist(category);
            em.flush();
            return category;
        });
    }

    public Category update(Category category) {
        return executeWrite(em -> {
            Category merged = em.merge(category);
            em.flush();
            return merged;
        });
    }

    public Optional<Category> deactivate(Long id) {
        return executeWrite(em -> {
            Category category = em.find(Category.class, id);
            if (category == null) {
                return Optional.empty();
            }
            category.setActive(Boolean.FALSE);
            Category merged = em.merge(category);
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
