package com.tecnoweb.correo.modules.pagos;

import com.tecnoweb.correo.shared.infra.db.HibernateUtil;
import com.tecnoweb.correo.shared.infra.db.models.Cuota;
import com.tecnoweb.correo.shared.infra.db.models.PlanPago;
import jakarta.persistence.EntityManager;
import java.util.List;
import org.hibernate.Hibernate;

public class PagoRepository {

    public Cuota findProximaCuotaPendiente(Long ventaId) {
        EntityManager em = HibernateUtil.getEntityManager();
        try {
            List<Cuota> cuotas = em.createQuery(
                    "SELECT c FROM Cuota c "
                            + "JOIN FETCH c.planPago p "
                            + "JOIN FETCH p.venta v "
                            + "JOIN FETCH v.cliente cl "
                            + "WHERE v.id = :ventaId AND UPPER(c.estadoCuota) = 'PENDIENTE' "
                            + "ORDER BY c.nroCuota ASC",
                    Cuota.class
            ).setParameter("ventaId", ventaId).setMaxResults(1).getResultList();
            if (cuotas.isEmpty()) {
                return null;
            }
            Cuota cuota = cuotas.get(0);
            PlanPago plan = cuota.getPlanPago();
            if (plan != null) {
                Hibernate.initialize(plan.getCuotas());
            }
            return cuota;
        } finally {
            em.close();
        }
    }

    public boolean existeVenta(Long ventaId) {
        EntityManager em = HibernateUtil.getEntityManager();
        try {
            Long count = em.createQuery("SELECT COUNT(v) FROM Venta v WHERE v.id = :ventaId", Long.class)
                    .setParameter("ventaId", ventaId)
                    .getSingleResult();
            return count != null && count > 0;
        } finally {
            em.close();
        }
    }

    public void registrarPaymentNumber(Long cuotaId, String paymentNumber) {
        EntityManager em = HibernateUtil.getEntityManager();
        try {
            em.getTransaction().begin();
            Cuota cuota = em.find(Cuota.class, cuotaId);
            if (cuota == null) {
                em.getTransaction().rollback();
                throw new IllegalStateException("Cuota no encontrada");
            }
            cuota.setIdTransaccionPagoFacil(paymentNumber);
            em.merge(cuota);
            em.getTransaction().commit();
        } catch (Exception e) {
            if (em.getTransaction().isActive()) {
                em.getTransaction().rollback();
            }
            throw e;
        } finally {
            em.close();
        }
    }
}
