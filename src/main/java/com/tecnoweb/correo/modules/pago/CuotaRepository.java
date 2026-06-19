package com.tecnoweb.correo.modules.pago;

import com.tecnoweb.correo.shared.infra.db.HibernateUtil;
import com.tecnoweb.correo.shared.infra.db.models.Cuota;
import com.tecnoweb.correo.shared.infra.db.models.PlanPago;
import jakarta.persistence.EntityManager;
import java.util.List;

public class CuotaRepository {

    public Cuota obtenerMontoCuota(Long cuotaId) {
        EntityManager em = HibernateUtil.getEntityManager();
        try {
            Cuota cuota = em.find(Cuota.class, cuotaId);
            if (cuota != null) {
                // Inicializar relaciones perezosas si existen
                if (cuota.getPlanPago() != null && cuota.getPlanPago().getVenta() != null) {
                    cuota.getPlanPago().getVenta().getCliente().getEmail();
                }
            }
            return cuota;
        } finally {
            em.close();
        }
    }

    public void guardar(Cuota cuota) {
        EntityManager em = HibernateUtil.getEntityManager();
        try {
            em.getTransaction().begin();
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

    /**
     * Busca una cuota por su ID de transacción de PagoFácil (campo PedidoID del callback).
     */
    public Cuota buscarPorTransaccion(String transaccionId) {
        if (transaccionId == null || transaccionId.isBlank()) {
            return null;
        }
        EntityManager em = HibernateUtil.getEntityManager();
        try {
            List<Cuota> result = em.createQuery(
                    "SELECT c FROM Cuota c WHERE c.idTransaccionPagoFacil = :transaccionId",
                    Cuota.class
            ).setParameter("transaccionId", transaccionId).setMaxResults(1).getResultList();

            if (!result.isEmpty()) {
                Cuota cuota = result.get(0);
                // Forzar carga de relaciones perezosas necesarias
                if (cuota.getPlanPago() != null) {
                    PlanPago plan = cuota.getPlanPago();
                    plan.getTipoPago(); // forzar carga
                    if (plan.getVenta() != null) {
                        plan.getVenta().getCliente().getEmail();
                    }
                }
                return cuota;
            }
            return null;
        } finally {
            em.close();
        }
    }

    /**
     * Marca la cuota como COMPLETADO en una sola transacción atómica.
     * - CONTADO: el plan se marca como COMPLETADO inmediatamente.
     * - CREDITO: solo se marca el plan como COMPLETADO si NO quedan cuotas pendientes.
     *
     * @return true si el plan de pago también fue completado, false si aún quedan cuotas pendientes.
     */
    public boolean completarCuotaYEvaluarPlan(Long cuotaId) {
        EntityManager em = HibernateUtil.getEntityManager();
        try {
            em.getTransaction().begin();

            Cuota cuota = em.find(Cuota.class, cuotaId);
            if (cuota == null) {
                em.getTransaction().rollback();
                return false;
            }

            // 1. Marcar la cuota como COMPLETADO
            cuota.setEstadoCuota("COMPLETADO");
            em.merge(cuota);

            PlanPago plan = em.find(PlanPago.class, cuota.getPlanPago().getId());
            boolean planCompletado = false;

            if ("CONTADO".equalsIgnoreCase(plan.getTipoPago())) {
                // Plan CONTADO: única cuota pagada → plan COMPLETADO
                plan.setEstadoPlan("COMPLETADO");
                em.merge(plan);
                planCompletado = true;

            } else {
                // Plan CREDITO: contar cuotas que aún NO están COMPLETADO (excluyendo la recién marcada)
                Long pendientes = em.createQuery(
                        "SELECT COUNT(c) FROM Cuota c WHERE c.planPago.id = :planId AND c.estadoCuota <> 'COMPLETADO'",
                        Long.class
                ).setParameter("planId", plan.getId()).getSingleResult();

                if (pendientes == 0) {
                    // Todas las cuotas completadas → plan COMPLETADO
                    plan.setEstadoPlan("COMPLETADO");
                    em.merge(plan);
                    planCompletado = true;
                }
            }

            em.getTransaction().commit();
            return planCompletado;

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
