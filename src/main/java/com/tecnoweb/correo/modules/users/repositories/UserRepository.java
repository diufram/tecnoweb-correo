package com.tecnoweb.correo.modules.users.repositories;

import com.tecnoweb.correo.shared.infra.db.HibernateUtil;
import com.tecnoweb.correo.shared.infra.db.models.Category;
import com.tecnoweb.correo.shared.infra.db.models.Priority;
import com.tecnoweb.correo.shared.infra.db.models.Role;
import com.tecnoweb.correo.shared.infra.db.models.User;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityTransaction;
import jakarta.persistence.TypedQuery;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;
import java.util.function.Supplier;

/**
 * Persistence repository for {@link User} entities mapped to table {@code usuario},
 * including their {@link Role}, {@link Category} ({@code usuario_categoria}),
 * and {@link Priority} ({@code usuario_prioridad}) associations.
 */
public class UserRepository {

    private final Supplier<EntityManager> entityManagerSupplier;

    public UserRepository() {
        this(HibernateUtil::getEntityManager);
    }

    public UserRepository(Supplier<EntityManager> entityManagerSupplier) {
        this.entityManagerSupplier = entityManagerSupplier;
    }

    public List<User> findAll(Boolean activeFilter) {
        return executeRead(em -> {
            StringBuilder jpql = new StringBuilder(
                    "SELECT DISTINCT u FROM User u "
                            + "LEFT JOIN FETCH u.role "
                            + "LEFT JOIN FETCH u.categories "
                            + "LEFT JOIN FETCH u.priorities");
            if (activeFilter != null) {
                jpql.append(" WHERE u.active = :active");
            }
            jpql.append(" ORDER BY u.id ASC");

            TypedQuery<User> query = em.createQuery(jpql.toString(), User.class);
            if (activeFilter != null) {
                query.setParameter("active", activeFilter);
            }
            List<User> users = query.getResultList();
            users.forEach(this::initializeRelations);
            return users;
        });
    }

    public Optional<User> findById(Long id) {
        return executeRead(em -> {
            List<User> results = em.createQuery(
                            "SELECT DISTINCT u FROM User u "
                                    + "LEFT JOIN FETCH u.role "
                                    + "LEFT JOIN FETCH u.categories "
                                    + "LEFT JOIN FETCH u.priorities "
                                    + "WHERE u.id = :id",
                            User.class)
                    .setParameter("id", id)
                    .getResultList();
            if (results.isEmpty()) {
                return Optional.empty();
            }
            User user = results.get(0);
            initializeRelations(user);
            return Optional.of(user);
        });
    }

    public Optional<User> findByEmailIgnoreCase(String email) {
        return executeRead(em -> em.createQuery(
                        "SELECT u FROM User u WHERE LOWER(u.email) = LOWER(:email)",
                        User.class)
                .setParameter("email", email)
                .setMaxResults(1)
                .getResultStream()
                .findFirst());
    }

    public Optional<Role> findRoleByNameIgnoreCase(String roleName) {
        return executeRead(em -> em.createQuery(
                        "SELECT r FROM Role r WHERE LOWER(r.name) = LOWER(:name)",
                        Role.class)
                .setParameter("name", roleName)
                .setMaxResults(1)
                .getResultStream()
                .findFirst());
    }

    public List<Role> findAllRoles() {
        return executeRead(em -> em.createQuery(
                        "SELECT r FROM Role r ORDER BY r.id ASC",
                        Role.class)
                .getResultList());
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

    public List<Priority> findPrioritiesByIds(List<Long> ids) {
        if (ids == null || ids.isEmpty()) {
            return List.of();
        }
        return executeRead(em -> em.createQuery(
                        "SELECT p FROM Priority p WHERE p.id IN :ids ORDER BY p.weightLevel ASC, p.id ASC",
                        Priority.class)
                .setParameter("ids", ids)
                .getResultList());
    }

    public User create(User user) {
        return executeWrite(em -> {
            em.persist(user);
            em.flush();
            initializeRelations(user);
            return user;
        });
    }

    public User update(User user) {
        return executeWrite(em -> {
            User merged = em.merge(user);
            em.flush();
            initializeRelations(merged);
            return merged;
        });
    }

    public Optional<User> deactivate(Long id) {
        return executeWrite(em -> {
            List<User> results = em.createQuery(
                            "SELECT DISTINCT u FROM User u "
                                    + "LEFT JOIN FETCH u.role "
                                    + "LEFT JOIN FETCH u.categories "
                                    + "LEFT JOIN FETCH u.priorities "
                                    + "WHERE u.id = :id",
                            User.class)
                    .setParameter("id", id)
                    .getResultList();
            if (results.isEmpty()) {
                return Optional.empty();
            }
            User user = results.get(0);
            user.setActive(Boolean.FALSE);
            User merged = em.merge(user);
            em.flush();
            initializeRelations(merged);
            return Optional.of(merged);
        });
    }

    private void initializeRelations(User user) {
        if (user == null) {
            return;
        }
        if (user.getRole() != null) {
            user.getRole().getName();
        }
        if (user.getCategories() != null) {
            user.getCategories().forEach(Category::getName);
        }
        if (user.getPriorities() != null) {
            user.getPriorities().forEach(Priority::getName);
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
