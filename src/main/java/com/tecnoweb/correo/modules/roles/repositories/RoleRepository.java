package com.tecnoweb.correo.modules.roles.repositories;

import com.tecnoweb.correo.shared.infra.db.HibernateUtil;
import com.tecnoweb.correo.shared.infra.db.models.Role;
import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;
import java.util.List;
import java.util.Optional;
import java.util.function.Function;
import java.util.function.Supplier;

public class RoleRepository {

    private final Supplier<EntityManager> entityManagerSupplier;

    public RoleRepository() {
        this(HibernateUtil::getEntityManager);
    }

    public RoleRepository(Supplier<EntityManager> entityManagerSupplier) {
        this.entityManagerSupplier = entityManagerSupplier;
    }

    public List<Role> findAll(Boolean internalFilter) {
        return executeRead(em -> {
            StringBuilder jpql = new StringBuilder("SELECT r FROM Role r");
            if (internalFilter != null) {
                jpql.append(" WHERE r.internal = :internal");
            }
            jpql.append(" ORDER BY r.id ASC");

            TypedQuery<Role> query = em.createQuery(jpql.toString(), Role.class);
            if (internalFilter != null) {
                query.setParameter("internal", internalFilter);
            }
            return query.getResultList();
        });
    }

    public Optional<Role> findByNameIgnoreCase(String roleName) {
        if (roleName == null || roleName.isBlank()) {
            return Optional.empty();
        }
        return executeRead(em -> em.createQuery(
                        "SELECT r FROM Role r WHERE LOWER(r.name) = LOWER(:name)",
                        Role.class)
                .setParameter("name", roleName.trim())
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
