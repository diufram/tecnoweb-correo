package com.tecnoweb.correo.modules.pagos;

import com.tecnoweb.correo.shared.infra.db.HibernateUtil;
import com.tecnoweb.correo.shared.infra.db.models.Cuota;
import com.tecnoweb.correo.shared.infra.db.models.PlanPago;
import jakarta.persistence.EntityManager;
import java.util.List;

public class PagoCallbackRepository {

    public boolean marcarPago(String paymentNumber, boolean pagado) {
        EntityManager em = HibernateUtil.getEntityManager();
        try {
            em.getTransaction().begin();

            List<Cuota> cuotas = em.createQuery(
                    "SELECT c FROM Cuota c "
                            + "JOIN FETCH c.planPago p "
                            + "JOIN FETCH p.venta v "
                            + "WHERE c.idTransaccionPagoFacil = :paymentNumber",
                    Cuota.class
            ).setParameter("paymentNumber", paymentNumber).setMaxResults(1).getResultList();

            if (cuotas.isEmpty()) {
                em.getTransaction().rollback();
                return false;
            }

            Cuota cuota = cuotas.get(0);
            if (pagado) {
                cuota.setEstadoCuota("PAGADO");
            }

            PlanPago plan = cuota.getPlanPago();
            List<Cuota> cuotasPlan = em.createQuery(
                    "SELECT c FROM Cuota c WHERE c.planPago.id = :planId",
                    Cuota.class
            ).setParameter("planId", plan.getId()).getResultList();

            boolean todasPagadas = !cuotasPlan.isEmpty()
                    && cuotasPlan.stream().allMatch(c -> "PAGADO".equalsIgnoreCase(c.getEstadoCuota()));

            if (todasPagadas) {
                plan.setEstadoPlan("PAGADO");
                plan.getVenta().setEstadoVenta("PAGADO");
            } else if (pagado) {
                plan.setEstadoPlan("PENDIENTE");
                plan.getVenta().setEstadoVenta("PENDIENTE_PAGO");
            }

            em.merge(cuota);
            em.merge(plan);
            em.merge(plan.getVenta());
            em.getTransaction().commit();
            return true;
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
