package com.tecnoweb.correo.modules.roles.repositories;

import com.tecnoweb.correo.shared.infra.db.HibernateUtil;
import com.tecnoweb.correo.shared.infra.db.models.Role;
import jakarta.persistence.EntityManager;
import jakarta.persistence.TypedQuery;
import java.util.List;
import java.util.function.Supplier;

/**
 * Persistence repository for read operations on {@link Role} entities mapped to table {@code rol}.
 */
public class RoleRepository {

    private final Supplier<EntityManager> entityManagerSupplier;

    public RoleRepository() {
        this(HibernateUtil::getEntityManager);
    }

    public RoleRepository(Supplier<EntityManager> entityManagerSupplier) {
        this.entityManagerSupplier = entityManagerSupplier;
    }

    public List<Role> findAll(Boolean internalFilter) {
        EntityManager em = entityManagerSupplier.get();
        try {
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
        } finally {
            em.close();
        }
    }
}
