package com.tecnoweb.correo.modules.users.repositories;

import com.tecnoweb.correo.shared.infra.db.HibernateUtil;
import com.tecnoweb.correo.shared.infra.db.models.Category;
import com.tecnoweb.correo.shared.infra.db.models.Priority;
import com.tecnoweb.correo.shared.infra.db.models.User;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityTransaction;
import jakarta.persistence.TypedQuery;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;
import java.util.function.Supplier;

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
        if (id == null) {
            return Optional.empty();
        }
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
        if (email == null || email.isBlank()) {
            return Optional.empty();
        }
        return executeRead(em -> em.createQuery(
                        "SELECT u FROM User u LEFT JOIN FETCH u.role WHERE LOWER(u.email) = LOWER(:email)",
                        User.class)
                .setParameter("email", email.trim())
                .setMaxResults(1)
                .getResultStream()
                .findFirst());
    }

    public Optional<User> findActiveByEmailIgnoreCase(String email) {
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

    public Optional<User> findActiveInternalByEmailIgnoreCase(String email) {
        if (email == null || email.isBlank()) {
            return Optional.empty();
        }
        return executeRead(em -> em.createQuery(
                        "SELECT u FROM User u LEFT JOIN FETCH u.role "
                                + "WHERE LOWER(u.email) = LOWER(:email) "
                                + "AND u.active = true AND u.role.internal = true",
                        User.class)
                .setParameter("email", email.trim())
                .setMaxResults(1)
                .getResultStream()
                .findFirst());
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
            directors.forEach(this::initializeRelations);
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
            supportUsers.forEach(this::initializeRelations);
            return supportUsers;
        });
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
