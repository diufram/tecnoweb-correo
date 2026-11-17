package com.tecnoweb.correo.modules.faq.repositories;

import com.tecnoweb.correo.shared.infra.db.HibernateUtil;
import com.tecnoweb.correo.shared.infra.db.models.Faq;
import jakarta.persistence.EntityManager;
import java.util.List;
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

    public List<Faq> findAll() {
        return executeRead(em -> em.createQuery("SELECT f FROM Faq f ORDER BY f.id ASC", Faq.class)
                .getResultList());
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
