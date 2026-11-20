package com.tecnoweb.correo.modules.notifications.repositories;

import com.tecnoweb.correo.shared.infra.db.HibernateUtil;
import com.tecnoweb.correo.shared.infra.db.models.Notification;
import com.tecnoweb.correo.shared.infra.db.models.Ticket;
import com.tecnoweb.correo.shared.infra.db.models.User;
import jakarta.persistence.EntityManager;
import jakarta.persistence.EntityTransaction;
import jakarta.persistence.TypedQuery;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;
import java.util.function.Supplier;

public class NotificationRepository {

    private final Supplier<EntityManager> entityManagerSupplier;

    public NotificationRepository() {
        this(HibernateUtil::getEntityManager);
    }

    public NotificationRepository(Supplier<EntityManager> entityManagerSupplier) {
        this.entityManagerSupplier = entityManagerSupplier;
    }

    public Notification create(Notification notification) {
        if (notification == null) {
            return null;
        }
        return executeWrite(em -> {
            attachReferences(em, notification);
            em.persist(notification);
            em.flush();
            return notification;
        }, notification);
    }

    public List<Notification> createAll(List<Notification> notifications) {
        if (notifications == null || notifications.isEmpty()) {
            return List.of();
        }
        return executeWrite(em -> {
            List<Notification> persisted = new ArrayList<>(notifications.size());
            for (Notification notification : notifications) {
                if (notification == null) {
                    continue;
                }
                attachReferences(em, notification);
                em.persist(notification);
                persisted.add(notification);
            }
            em.flush();
            return persisted;
        }, notifications);
    }

    public long countByUserId(Long userIdFilter) {
        return executeRead(em -> {
            StringBuilder jpql = new StringBuilder("SELECT COUNT(n) FROM Notification n");
            if (userIdFilter != null) {
                jpql.append(" WHERE n.user.id = :userId");
            }
            TypedQuery<Long> query = em.createQuery(jpql.toString(), Long.class);
            if (userIdFilter != null) {
                query.setParameter("userId", userIdFilter);
            }
            Long count = query.getSingleResult();
            return count == null ? 0L : count;
        }, 0L);
    }

    public List<Notification> findPageWithDetails(Long userIdFilter, int page, int limit) {
        if (page <= 0 || limit <= 0) {
            return List.of();
        }
        int offset = (page - 1) * limit;
        return executeRead(em -> {
            StringBuilder idJpql = new StringBuilder("SELECT n.id FROM Notification n");
            if (userIdFilter != null) {
                idJpql.append(" WHERE n.user.id = :userId");
            }
            idJpql.append(" ORDER BY n.createdAt DESC, n.id DESC");

            TypedQuery<Long> idQuery = em.createQuery(idJpql.toString(), Long.class);
            if (userIdFilter != null) {
                idQuery.setParameter("userId", userIdFilter);
            }
            List<Long> pageIds = idQuery
                    .setFirstResult(offset)
                    .setMaxResults(limit)
                    .getResultList();
            if (pageIds.isEmpty()) {
                return List.of();
            }

            List<Notification> fetched = em.createQuery(
                            "SELECT DISTINCT n FROM Notification n "
                                    + "LEFT JOIN FETCH n.user u "
                                    + "LEFT JOIN FETCH u.role "
                                    + "LEFT JOIN FETCH n.ticket "
                                    + "WHERE n.id IN :ids",
                            Notification.class)
                    .setParameter("ids", pageIds)
                    .getResultList();

            Map<Long, Notification> byId = new LinkedHashMap<>();
            for (Notification notification : fetched) {
                initializeRelations(notification);
                byId.put(notification.getId(), notification);
            }
            return pageIds.stream()
                    .map(byId::get)
                    .filter(n -> n != null)
                    .toList();
        }, List.of());
    }

    private void attachReferences(EntityManager em, Notification notification) {
        if (notification.getUser() != null && notification.getUser().getId() != null) {
            notification.setUser(em.getReference(User.class, notification.getUser().getId()));
        }
        if (notification.getTicket() != null && notification.getTicket().getId() != null) {
            notification.setTicket(em.getReference(Ticket.class, notification.getTicket().getId()));
        }
        notification.setRead(Boolean.FALSE);
        notification.setReadAt(null);
    }

    private void initializeRelations(Notification notification) {
        if (notification == null) {
            return;
        }
        if (notification.getUser() != null) {
            notification.getUser().getEmail();
            if (notification.getUser().getRole() != null) {
                notification.getUser().getRole().getName();
            }
        }
        if (notification.getTicket() != null) {
            notification.getTicket().getCode();
        }
    }

    private <T> T executeRead(Function<EntityManager, T> work, T fallbackWhenDisabled) {
        if (entityManagerSupplier == null) {
            return fallbackWhenDisabled;
        }
        EntityManager em = entityManagerSupplier.get();
        if (em == null) {
            return fallbackWhenDisabled;
        }
        try {
            return work.apply(em);
        } finally {
            em.close();
        }
    }

    private <T> T executeWrite(Function<EntityManager, T> work, T fallbackWhenDisabled) {
        if (entityManagerSupplier == null) {
            return fallbackWhenDisabled;
        }
        EntityManager em = entityManagerSupplier.get();
        if (em == null) {
            return fallbackWhenDisabled;
        }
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
